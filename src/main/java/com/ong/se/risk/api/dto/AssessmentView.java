// DTO AssessmentView du module M9.
package com.ong.se.risk.api.dto;
import java.time.Instant; import java.util.UUID;
public record AssessmentView(UUID id, UUID riskId, int probability, int impact, int criticality, String status, String comment, UUID assessedBy, Instant assessedAt, String type, Integer previousCriticality, Instant nextReviewAt) {}
