// DTO CreateRealisationRequest du module M3.
package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateRealisationRequest(
		BigDecimal value,
		LocalDate periodStart,
		LocalDate periodEnd,
		@Size(max = 255) String source,
		@Size(max = 5000) String justification,
		@Size(max = 255) String zoneLabel,
		UUID disaggregationId,
		@Size(max = 100) String disaggregationValue,
		BigDecimal numerator,
		BigDecimal denominator,
		@Size(max = 5000) String textValue) {
}
