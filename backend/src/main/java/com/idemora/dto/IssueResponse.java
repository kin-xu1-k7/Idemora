package com.idemora.dto;
import com.idemora.model.Issue;
import com.idemora.model.enums.*;
import java.time.Instant;
public record IssueResponse(Long id,String title,String description,IssueStatus status,IssuePriority priority,
 Instant createdAt,Instant updatedAt,long version) {
 public static IssueResponse from(Issue i){return new IssueResponse(i.getId(),i.getTitle(),i.getDescription(),
  i.getStatus(),i.getPriority(),i.getCreatedAt(),i.getUpdatedAt(),i.getVersion());}
}
