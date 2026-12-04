// DTO RecommendationView du module M7.
package com.ong.se.evaluation.api.dto;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
public record RecommendationView(UUID id, UUID evaluationId, String criterion, String title, String description, String priority, UUID ownerId, LocalDate dueDate, String status, Instant verifiedAt, UUID verifiedBy, Instant createdAt) {}
