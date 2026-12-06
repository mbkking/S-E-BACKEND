// DTO DashboardSeriesView du module M6 : séries temporelles prêtes pour graphiques.
package com.ong.se.dashboard.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record DashboardSeriesView(
		String section,
		String profile,
		String sourceStatus,
		DashboardScopeView scope,
		DashboardPeriodView period,
		List<DashboardSeries> series,
		Instant generatedAt) {

	public record DashboardSeries(
			String metric,
			String unit,
			String source,
			String sourceStatus,
			List<SeriesPoint> points) {
	}

	public record SeriesPoint(
			String period,
			LocalDate periodStart,
			LocalDate periodEnd,
			BigDecimal value,
			BigDecimal numerator,
			BigDecimal denominator) {
	}
}
