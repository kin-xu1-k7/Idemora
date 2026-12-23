package com.idemora.dto;
import com.idemora.model.enums.IssuePriority;
import jakarta.validation.constraints.*;
public record UpdateIssueRequest(@NotBlank @Size(max=160) String title,
 @NotBlank @Size(max=10000) String description,@NotNull IssuePriority priority,
 @NotNull @PositiveOrZero Long version) {}
