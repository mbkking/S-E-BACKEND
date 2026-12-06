// DTO EvaluationReportVersionView du module M7.
package com.ong.se.evaluation.api.dto;

import java.time.Instant;
import java.util.UUID;

public record EvaluationReportVersionView(
        UUID id,
        UUID evaluationId,
        int versionNumber,
        UUID publishedBy,
        Instant publishedAt,
        UUID documentId,
        String comment) {
}
