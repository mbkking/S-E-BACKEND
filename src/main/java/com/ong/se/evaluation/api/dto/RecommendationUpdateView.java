// DTO RecommendationUpdateView du module M7.
package com.ong.se.evaluation.api.dto;
import java.time.Instant; import java.util.UUID;
public record RecommendationUpdateView(UUID id, String progressComment, Integer progressPercent, String status, UUID createdBy, Instant createdAt) {}
