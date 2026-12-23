package com.idemora.model;
import com.idemora.model.enums.*;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="issues")
public class Issue {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=160) private String title;
 @Column(nullable=false,columnDefinition="TEXT") private String description;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=24) private IssueStatus status;
 @Enumerated(EnumType.STRING) @Column(nullable=false,length=16) private IssuePriority priority;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 @Column(name="updated_at",nullable=false) private Instant updatedAt;
 @Version @Column(nullable=false) private long version;
 protected Issue() {}
 public Issue(String title,String description,IssuePriority priority) {
  this.title=title; this.description=description; this.priority=priority; this.status=IssueStatus.OPEN;
  this.createdAt=Instant.now(); this.updatedAt=createdAt;
 }
 public void update(String title,String description,IssuePriority priority) {
  this.title=title; this.description=description; this.priority=priority; this.updatedAt=Instant.now();
 }
 public void changeStatus(IssueStatus status) { this.status=status; this.updatedAt=Instant.now(); }
 public Long getId(){return id;} public String getTitle(){return title;} public String getDescription(){return description;}
 public IssueStatus getStatus(){return status;} public IssuePriority getPriority(){return priority;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;} public long getVersion(){return version;}
}
