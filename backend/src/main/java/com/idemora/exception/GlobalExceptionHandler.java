package com.idemora.exception;
import com.idemora.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingRequestHeaderException;
import java.time.Instant;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
@RestControllerAdvice
public class GlobalExceptionHandler {
 private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
 @ExceptionHandler(IssueNotFoundException.class) ResponseEntity<ApiError> missing(IssueNotFoundException e,HttpServletRequest r){
  return make(HttpStatus.NOT_FOUND,e.getMessage(),r,Map.of());
 }
 @ExceptionHandler({IdempotencyConflictException.class,VersionConflictException.class})
 ResponseEntity<ApiError> conflict(RuntimeException e,HttpServletRequest r){return make(HttpStatus.CONFLICT,e.getMessage(),r,Map.of());}
 @ExceptionHandler(OptimisticLockingFailureException.class)
 ResponseEntity<ApiError> optimistic(OptimisticLockingFailureException e,HttpServletRequest r){
  return make(HttpStatus.CONFLICT,"Issue was modified by another request; fetch the latest version and retry",r,Map.of());
 }
 @ExceptionHandler(MethodArgumentNotValidException.class)
 ResponseEntity<ApiError> invalid(MethodArgumentNotValidException e,HttpServletRequest r){
  Map<String,String> fields=new TreeMap<>();e.getBindingResult().getFieldErrors().forEach(x->fields.putIfAbsent(x.getField(),x.getDefaultMessage()));
  return make(HttpStatus.BAD_REQUEST,"Request validation failed",r,fields);
 }
 @ExceptionHandler({IllegalArgumentException.class,HttpMessageNotReadableException.class,MissingRequestHeaderException.class})
 ResponseEntity<ApiError> bad(Exception e,HttpServletRequest r){
  log.warn("Rejected request {} {}: {}", r.getMethod(), r.getRequestURI(), e.getMessage(), e);
  return make(HttpStatus.BAD_REQUEST,"Request is invalid",r,Map.of());
 }
 @ExceptionHandler(Exception.class)
 ResponseEntity<ApiError> unexpected(Exception e,HttpServletRequest r){return make(HttpStatus.INTERNAL_SERVER_ERROR,"An unexpected error occurred",r,Map.of());}
 private ResponseEntity<ApiError> make(HttpStatus s,String m,HttpServletRequest r,Map<String,String> f){
  return ResponseEntity.status(s).body(new ApiError(Instant.now(),s.value(),s.getReasonPhrase(),m,r.getRequestURI(),f));
 }
}
