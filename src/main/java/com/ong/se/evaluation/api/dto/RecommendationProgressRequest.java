// DTO RecommendationProgressRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.util.List;
import java.util.UUID;

public record RecommendationProgressRequest(
        String progressComment,
        Integer progressPercent,
        String status,
        String implementationNote,
        List<UUID> evidenceDocumentIds) {
}
