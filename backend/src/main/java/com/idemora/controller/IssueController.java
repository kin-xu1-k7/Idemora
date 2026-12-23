package com.idemora.controller;
import org.springframework.data.web.PageableDefault;
import com.idemora.dto.*;
import com.idemora.model.enums.IssueStatus;
import com.idemora.core.idempotency.IdempotencyExecutor;
import com.idemora.service.IssueService;
import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/issues")
public class IssueController {
 private final IssueService issues; private final IdempotencyExecutor idempotency;
 public IssueController(IssueService issues,IdempotencyExecutor idempotency){this.issues=issues;this.idempotency=idempotency;}
 @PostMapping public ResponseEntity<IssueResponse> create(@RequestHeader("Idempotency-Key") String key,
  @Valid @RequestBody CreateIssueRequest request){
  if(key.isBlank()||key.length()>128)throw new IllegalArgumentException("Idempotency-Key must contain 1 to 128 characters");
  var result=idempotency.execute(key,request,IssueResponse.class,201,()->issues.create(request));
  return ResponseEntity.status(result.status()).header("Idempotency-Replayed",Boolean.toString(result.replayed())).body(result.body());
 }
 @GetMapping("/{id}") public IssueResponse get(@PathVariable("id") Long id){return issues.get(id);}
 @GetMapping public Page<IssueResponse> list(@RequestParam(required=false) IssueStatus status,
  @PageableDefault(size=20,sort="createdAt",direction=Sort.Direction.DESC) Pageable pageable){
  Pageable bounded = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 100), pageable.getSort());
  return issues.list(status,bounded);
 }
 @PutMapping("/{id}") public IssueResponse update(@PathVariable("id") Long id,@Valid @RequestBody UpdateIssueRequest r){return issues.update(id,r);}
 @PatchMapping("/{id}/status") public IssueResponse status(@PathVariable("id") Long id,@Valid @RequestBody ChangeStatusRequest r){return issues.changeStatus(id,r);}
}
