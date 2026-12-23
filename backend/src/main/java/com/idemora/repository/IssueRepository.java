package com.idemora.repository;
import com.idemora.model.Issue;
import com.idemora.model.enums.IssueStatus;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface IssueRepository extends JpaRepository<Issue,Long> {
 Page<Issue> findByStatus(IssueStatus status,Pageable pageable);
}
