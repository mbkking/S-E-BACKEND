// DTO EvaluationEvaluatorView du module M7.
package com.ong.se.evaluation.api.dto;

import java.time.Instant;
import java.util.UUID;

public record EvaluationEvaluatorView(
        UUID id,
        UUID evaluationId,
        UUID userId,
        String role,
        UUID addedBy,
        Instant addedAt) {
}
