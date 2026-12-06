// DTO DashboardFiltersView du module M6 : valeurs de filtres disponibles.
package com.ong.se.dashboard.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record DashboardFiltersView(
		String profile,
		List<String> roles,
		List<FilterOption> organizations,
		List<FilterOption> projects,
		List<FilterOption> components,
		List<FilterOption> donors,
		List<FilterOption> regions,
		List<FilterOption> departments,
		List<FilterOption> communes,
		List<FilterOption> villages,
		List<String> projectStatuses,
		List<String> indicatorLevels,
		List<String> granularities,
		List<String> profiles,
		DashboardScopeView scope,
		Instant generatedAt) {

	public record FilterOption(UUID id, String code, String label, Map<String, Object> attributes) {
	}
}
