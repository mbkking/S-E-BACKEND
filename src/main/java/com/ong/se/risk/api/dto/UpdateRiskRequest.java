// DTO UpdateRiskRequest du module M9.
package com.ong.se.risk.api.dto;
import java.time.Instant; import java.util.UUID;
public record UpdateRiskRequest(String title, String category, String description, String origin, UUID zoneId, Instant identifiedAt, String status, String justification, UUID activityId, UUID resultId, UUID correctiveActionId, UUID residualRiskId, Integer residualProbability, Integer residualImpact, Integer residualCriticality, UUID ownerId) {}
