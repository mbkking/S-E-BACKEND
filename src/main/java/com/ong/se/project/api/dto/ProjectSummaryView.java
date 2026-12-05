// DTO ProjectSummaryView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

public record ProjectSummaryView(UUID projectId, String code, String name, String status, long components,
		long activities, long teamMembers, long zones, long objectives, BigDecimal budget, String currency,
		Integer beneficiariesTarget, Map<String, Object> indicators) {
}
