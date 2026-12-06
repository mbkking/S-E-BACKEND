// DTO DashboardScopeView du module M6 : périmètre effectif d'un agrégat.
package com.ong.se.dashboard.api.dto;

import java.util.List;
import java.util.UUID;

public record DashboardScopeView(
		UUID organizationId,
		List<UUID> projectIds,
		List<UUID> zoneIds,
		List<UUID> componentIds,
		UUID donorId,
		List<String> statuses,
		List<String> indicatorLevels,
		String groupBy) {
}
