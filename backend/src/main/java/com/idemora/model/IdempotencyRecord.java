package com.idemora.model;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="idempotency_records")
public class IdempotencyRecord {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="idempotency_key",nullable=false,length=128,unique=true) private String idempotencyKey;
 @Column(name="request_fingerprint",nullable=false,length=64) private String requestFingerprint;
 @Column(name="response_status") private Integer responseStatus;
 @Column(name="response_body",columnDefinition="TEXT") private String responseBody;
 @Column(name="created_at",nullable=false) private Instant createdAt;
 @Column(name="expires_at",nullable=false) private Instant expiresAt;
 protected IdempotencyRecord() {}
 public String getRequestFingerprint(){return requestFingerprint;}
 public Integer getResponseStatus(){return responseStatus;}
 public String getResponseBody(){return responseBody;}
 public void complete(int status,String body){this.responseStatus=status;this.responseBody=body;}
}
