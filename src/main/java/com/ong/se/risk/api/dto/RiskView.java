// DTO RiskView du module M9.
package com.ong.se.risk.api.dto;
import java.time.Instant; import java.util.UUID;
public record RiskView(UUID id, UUID projectId, String code, String title, String category, String description, String origin, UUID zoneId, int probability, int impact, int criticality, String severity, UUID ownerId, String status, UUID activityId, UUID resultId, UUID correctiveActionId, UUID residualRiskId, String justification, Instant identifiedAt, Instant reviewedAt, Instant closedAt, Integer residualProbability, Integer residualImpact, Integer residualCriticality, Long version, Instant createdAt) {}
