package com.idemora.service;

import com.idemora.dto.*;
import com.idemora.model.Issue;
import com.idemora.model.enums.IssueStatus;
import com.idemora.exception.IssueNotFoundException;
import com.idemora.exception.VersionConflictException;
import com.idemora.repository.IssueRepository;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class IssueService {
    private final IssueRepository repository;

    public IssueService(IssueRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public IssueResponse create(CreateIssueRequest request) {
        Issue issue = repository.save(new Issue(
            request.title().trim(), request.description().trim(), request.priority()));
        return IssueResponse.from(issue);
    }

    @Transactional(readOnly = true)
    public IssueResponse get(Long id) {
        return IssueResponse.from(repository.findById(id)
            .orElseThrow(() -> new IssueNotFoundException(id)));
    }

    @Transactional(readOnly = true)
    public Page<IssueResponse> list(IssueStatus status, Pageable pageable) {
        Page<Issue> issues = status == null
            ? repository.findAll(pageable)
            : repository.findByStatus(status, pageable);
        return issues.map(IssueResponse::from);
    }

    @Transactional
    public IssueResponse update(Long id, UpdateIssueRequest request) {
        Issue issue = repository.findById(id)
            .orElseThrow(() -> new IssueNotFoundException(id));
        requireVersion(issue.getVersion(), request.version());
        issue.update(request.title().trim(), request.description().trim(), request.priority());
        repository.flush();
        return IssueResponse.from(issue);
    }

    @Transactional
    public IssueResponse changeStatus(Long id, ChangeStatusRequest request) {
        Issue issue = repository.findById(id)
            .orElseThrow(() -> new IssueNotFoundException(id));
        requireVersion(issue.getVersion(), request.version());
        issue.changeStatus(request.status());
        repository.flush();
        return IssueResponse.from(issue);
    }

    private void requireVersion(long actual, long expected) {
        if (actual != expected) {
            throw new VersionConflictException(
                "Stale issue version; current version is " + actual);
        }
    }
}
