// DTO RealisationView du module M3.
package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record RealisationView(
		UUID id,
		UUID indicatorId,
		BigDecimal value,
		LocalDate periodStart,
		LocalDate periodEnd,
		String status,
		String source,
		String justification,
		boolean manual,
		String zoneLabel,
		UUID disaggregationId,
		String disaggregationValue,
		UUID submittedBy,
		UUID validatedBy,
		String rejectionReason,
		Instant submittedAt,
		Instant validatedAt,
		Instant rejectedAt,
		Instant createdAt,
		Instant updatedAt,
		BigDecimal numerator,
		BigDecimal denominator,
		String textValue) {
}
