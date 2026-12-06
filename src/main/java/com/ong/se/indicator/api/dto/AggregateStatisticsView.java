// DTO AggregateStatisticsView du module M3 : agregation multi-indicateurs homogenes.
package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record AggregateStatisticsView(
		UUID projectId,
		String unit,
		String direction,
		String calculationMethod,
		LocalDate periodStart,
		LocalDate periodEnd,
		int indicatorCount,
		BigDecimal validatedRealisation,
		BigDecimal target,
		BigDecimal achievementRate,
		BigDecimal gap,
		String status) {
}
