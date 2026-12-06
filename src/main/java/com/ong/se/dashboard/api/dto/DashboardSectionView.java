// DTO DashboardSectionView du module M6 : section de tableau de bord.
package com.ong.se.dashboard.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record DashboardSectionView(
		String section,
		String profile,
		String sourceStatus,
		DashboardScopeView scope,
		DashboardPeriodView period,
		List<MetricView> metrics,
		Map<String, Object> details,
		Instant generatedAt) {
}
