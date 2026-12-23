package com.idemora.dto;
import jakarta.validation.constraints.PositiveOrZero;
import com.idemora.model.enums.IssueStatus;
import jakarta.validation.constraints.NotNull;
public record ChangeStatusRequest(@NotNull IssueStatus status,@NotNull @PositiveOrZero Long version) {}
