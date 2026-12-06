// DTO EvaluationView du module M7.
package com.ong.se.evaluation.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record EvaluationView(
        UUID id,
        UUID projectId,
        String type,
        String title,
        String objective,
        String methodology,
        String status,
        String scope,
        LocalDate plannedStart,
        LocalDate plannedEnd,
        LocalDate actualStart,
        LocalDate actualEnd,
        UUID leadEvaluatorId,
        Instant startedAt,
        Instant submittedAt,
        UUID submittedBy,
        Instant approvedAt,
        UUID approvedBy,
        Instant validatedAt,
        String validationComment,
        Instant rejectedAt,
        UUID rejectedBy,
        String rejectionReason,
        Instant publishedAt,
        UUID publishedBy,
        UUID reportDocumentId,
        int versionNumber,
        Instant createdAt,
        Instant updatedAt) {
}
