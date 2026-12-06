// DTO RecommendationView du module M7.
package com.ong.se.evaluation.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record RecommendationView(
        UUID id,
        UUID evaluationId,
        UUID projectId,
        String criterion,
        UUID findingId,
        String title,
        String description,
        String proposedAction,
        String priority,
        UUID ownerId,
        LocalDate dueDate,
        String status,
        int progressPercent,
        List<UUID> evidenceDocumentIds,
        String implementationNote,
        Instant lastProgressAt,
        Instant verifiedAt,
        UUID verifiedBy,
        String verificationComment,
        Instant closedAt,
        UUID closedBy,
        String closureComment,
        String cancelledReason,
        boolean overdue,
        Instant createdAt,
        Instant updatedAt) {
}
