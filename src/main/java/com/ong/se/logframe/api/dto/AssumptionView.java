// DTO AssumptionView du module M2.
package com.ong.se.logframe.api.dto;

import java.util.UUID;

public record AssumptionView(UUID id, UUID resultId, String description, String assumptionType,
		String likelihood, String impactLevel, String monitoringPlan) {
}
