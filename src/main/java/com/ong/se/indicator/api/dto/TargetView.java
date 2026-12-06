// DTO TargetView du module M3.
package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record TargetView(
		UUID id,
		UUID indicatorId,
		String periodType,
		LocalDate periodStart,
		LocalDate periodEnd,
		BigDecimal targetValue,
		UUID disaggregationId,
		String disaggregationValue,
		boolean active) {
}
