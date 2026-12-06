// DTO DisaggregationStatView du module M3.
package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record DisaggregationStatView(
		UUID disaggregationId,
		String dimension,
		String value,
		BigDecimal validatedRealisation,
		BigDecimal target,
		BigDecimal achievementRate,
		long realisationCount) {
}
