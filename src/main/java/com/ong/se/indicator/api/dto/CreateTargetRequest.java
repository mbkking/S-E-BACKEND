// DTO CreateTargetRequest du module M3.
package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateTargetRequest(
		@NotBlank @Size(max = 20) String periodType,
		@NotNull LocalDate periodStart,
		@NotNull LocalDate periodEnd,
		@NotNull BigDecimal targetValue,
		UUID disaggregationId,
		@Size(max = 100) String disaggregationValue) {
}
