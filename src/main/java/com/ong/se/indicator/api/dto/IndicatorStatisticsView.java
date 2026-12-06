// DTO IndicatorStatisticsView du module M3.
package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record IndicatorStatisticsView(
		UUID indicatorId,
		String unit,
		String direction,
		String calculationMethod,
		BigDecimal baseline,
		PerformanceView overall,
		List<PerformanceView> byPeriod,
		List<DisaggregationStatView> byDisaggregation) {
}
