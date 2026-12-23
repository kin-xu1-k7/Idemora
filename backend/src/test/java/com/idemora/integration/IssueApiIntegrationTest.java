package com.idemora.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import java.util.concurrent.*;
import java.util.*;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class IssueApiIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
        .withDatabaseName("retry_issue_test").withUsername("test").withPassword("test");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired JdbcTemplate jdbc;

    @Test
    void sameKeyAndPayloadReplaysOriginalResponse() throws Exception {
        String payload = "{\"title\":\"Retry-safe creation\",\"description\":\"Integration test\",\"priority\":\"HIGH\"}";
        String first = mvc.perform(post("/api/v1/issues").header("Idempotency-Key","integration-replay-001")
                .contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isCreated()).andExpect(header().string("Idempotency-Replayed","false"))
            .andReturn().getResponse().getContentAsString();

        mvc.perform(post("/api/v1/issues").header("Idempotency-Key","integration-replay-001")
                .contentType(MediaType.APPLICATION_JSON).content(payload))
            .andExpect(status().isCreated()).andExpect(header().string("Idempotency-Replayed","true"))
            .andExpect(content().json(first));
    }

    @Test
    void sameKeyWithDifferentPayloadReturnsConflict() throws Exception {
        mvc.perform(post("/api/v1/issues").header("Idempotency-Key","integration-mismatch-001")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"First\",\"description\":\"One\",\"priority\":\"LOW\"}"))
            .andExpect(status().isCreated());
        mvc.perform(post("/api/v1/issues").header("Idempotency-Key","integration-mismatch-001")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Different\",\"description\":\"Two\",\"priority\":\"HIGH\"}"))
            .andExpect(status().isConflict());
    }

    @Test
    void staleVersionUpdateReturnsConflict() throws Exception {
        String created = mvc.perform(post("/api/v1/issues").header("Idempotency-Key","integration-version-001")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Version test\",\"description\":\"Test\",\"priority\":\"MEDIUM\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        JsonNode issue = mapper.readTree(created);
        long id = issue.get("id").asLong();

        mvc.perform(put("/api/v1/issues/"+id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Updated\",\"description\":\"Updated\",\"priority\":\"HIGH\",\"version\":0}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.version",is(1)));
        mvc.perform(put("/api/v1/issues/"+id).contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Stale\",\"description\":\"Stale\",\"priority\":\"LOW\",\"version\":0}"))
            .andExpect(status().isConflict());
    }

    @Test
    void concurrentRequestsWithSameKeyCreateOnlyOneIssue() throws Exception {
        String payload = "{\"title\":\"Concurrent retry\",\"description\":\"Same key from many clients\",\"priority\":\"HIGH\"}";
        int workers = 8;
        ExecutorService pool = Executors.newFixedThreadPool(workers);
        CountDownLatch ready = new CountDownLatch(workers);
        CountDownLatch start = new CountDownLatch(1);
        try {
            List<Future<String>> futures = new ArrayList<>();
            for (int i = 0; i < workers; i++) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await();
                    return mvc.perform(post("/api/v1/issues")
                            .header("Idempotency-Key", "integration-concurrent-001")
                            .contentType(MediaType.APPLICATION_JSON).content(payload))
                        .andReturn().getResponse().getContentAsString();
                }));
            }
            ready.await();
            start.countDown();
            Set<Long> issueIds = new HashSet<>();
            for (Future<String> future : futures) {
                JsonNode response = mapper.readTree(future.get(15, TimeUnit.SECONDS));
                issueIds.add(response.get("id").asLong());
            }
            org.junit.jupiter.api.Assertions.assertEquals(1, issueIds.size(),
                "Concurrent retries must all replay the same issue");
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void expiredKeyCanBeClaimedForANewOperation() throws Exception {
        String key = "integration-expiry-001";
        mvc.perform(post("/api/v1/issues").header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Before expiry\",\"description\":\"First operation\",\"priority\":\"LOW\"}"))
            .andExpect(status().isCreated());

        jdbc.update("UPDATE idempotency_records SET expires_at = now() - interval '1 second' WHERE idempotency_key = ?", key);

        mvc.perform(post("/api/v1/issues").header("Idempotency-Key", key)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"After expiry\",\"description\":\"New operation\",\"priority\":\"HIGH\"}"))
            .andExpect(status().isCreated())
            .andExpect(header().string("Idempotency-Replayed", "false"))
            .andExpect(jsonPath("$.title").value("After expiry"));
    }

    @Test
    void missingIdempotencyKeyIsRejected() throws Exception {
        mvc.perform(post("/api/v1/issues").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"Missing key\",\"description\":\"Test\",\"priority\":\"LOW\"}"))
            .andExpect(status().isBadRequest());
    }
}
