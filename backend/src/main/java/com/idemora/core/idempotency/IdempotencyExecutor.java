package com.idemora.core.idempotency;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.idemora.model.IdempotencyRecord;
import com.idemora.exception.IdempotencyConflictException;
import com.idemora.repository.IdempotencyRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.function.Supplier;
@Component
public class IdempotencyExecutor {
 private final IdempotencyRepository repository;
 private final ObjectMapper mapper;
 public IdempotencyExecutor(IdempotencyRepository repository,ObjectMapper mapper){this.repository=repository;this.mapper=mapper;}
 @Transactional
 public <T> StoredResult<T> execute(String key,Object request,Class<T> type,int status,Supplier<T> operation){
  String fingerprint=fingerprint(request);
  repository.claimOrRefreshExpiredKey(key,fingerprint);
  IdempotencyRecord record=repository.findByKeyForUpdate(key)
   .orElseThrow(()->new IllegalStateException("Idempotency row was not created"));
  if(!MessageDigest.isEqual(record.getRequestFingerprint().getBytes(StandardCharsets.UTF_8),
                            fingerprint.getBytes(StandardCharsets.UTF_8)))
   throw new IdempotencyConflictException("Idempotency-Key was already used with a different request payload");
  if(record.getResponseBody()!=null){
   try{return new StoredResult<>(record.getResponseStatus(),mapper.readValue(record.getResponseBody(),type),true);}
   catch(Exception e){throw new IllegalStateException("Stored response cannot be deserialized",e);}
  }
  T body=operation.get();
  try{record.complete(status,mapper.writeValueAsString(body));}
  catch(Exception e){throw new IllegalStateException("Could not persist idempotent response",e);}
  return new StoredResult<>(status,body,false);
 }
 private String fingerprint(Object request){
  try{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(mapper.writeValueAsBytes(request)));}
  catch(Exception e){throw new IllegalStateException("Could not fingerprint request",e);}
 }
 public record StoredResult<T>(int status,T body,boolean replayed){}
}
