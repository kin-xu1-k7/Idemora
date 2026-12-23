package com.idemora.repository;

import com.idemora.model.IdempotencyRecord;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord, Long> {
    @Modifying
    @Query(value = "INSERT INTO idempotency_records (idempotency_key, request_fingerprint, created_at, expires_at) " +
        "VALUES (:key, :fingerprint, now(), now() + interval '24 hours') " +
        "ON CONFLICT (idempotency_key) DO UPDATE SET request_fingerprint = EXCLUDED.request_fingerprint, " +
        "response_status = NULL, response_body = NULL, created_at = now(), expires_at = now() + interval '24 hours' " +
        "WHERE idempotency_records.expires_at <= now()", nativeQuery = true)
    int claimOrRefreshExpiredKey(@Param("key") String key, @Param("fingerprint") String fingerprint);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select record from IdempotencyRecord record where record.idempotencyKey = :key")
    Optional<IdempotencyRecord> findByKeyForUpdate(@Param("key") String key);
}
