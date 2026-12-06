// DTO DashboardProfileView du module M6 : profil et sections accessibles.
package com.ong.se.dashboard.api.dto;

import java.time.Instant;
import java.util.List;

public record DashboardProfileView(
		String profile,
		List<String> roles,
		List<String> sections,
		List<String> permissions,
		DashboardScopeView scope,
		Instant generatedAt) {
}
