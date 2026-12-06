// DTO RecommendationSummaryView du module M7 : suivi agrege des recommandations.
package com.ong.se.evaluation.api.dto;

import java.util.List;
import java.util.UUID;

public record RecommendationSummaryView(
        UUID projectId,
        long total,
        long open,
        long inProgress,
        long implemented,
        long verified,
        long closed,
        long cancelled,
        long overdue,
        List<RecommendationView> items) {
}
