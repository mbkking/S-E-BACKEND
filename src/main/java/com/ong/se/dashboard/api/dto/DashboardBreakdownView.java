// DTO DashboardBreakdownView du module M6 : répartition par dimension.
package com.ong.se.dashboard.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public record DashboardBreakdownView(
		String section,
		String profile,
		String sourceStatus,
		DashboardScopeView scope,
		DashboardPeriodView period,
		String dimension,
		List<BreakdownItem> items,
		Instant generatedAt) {

	public record BreakdownItem(
			String key,
			String label,
			String unit,
			BigDecimal value,
			BigDecimal numerator,
			BigDecimal denominator,
			Map<String, Object> attributes) {
	}
}
