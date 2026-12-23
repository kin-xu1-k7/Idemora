package com.idemora.exception;
public class IssueNotFoundException extends RuntimeException {
 public IssueNotFoundException(Long id){super("Issue "+id+" was not found");}
}
