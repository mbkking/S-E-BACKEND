// DTO RecommendationUpdateView du module M7.
package com.ong.se.evaluation.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RecommendationUpdateView(
        UUID id,
        String updateType,
        String progressComment,
        Integer progressPercent,
        String status,
        List<UUID> evidenceDocumentIds,
        UUID createdBy,
        Instant createdAt) {
}
