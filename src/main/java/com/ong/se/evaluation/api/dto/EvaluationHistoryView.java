// DTO EvaluationHistoryView du module M7.
package com.ong.se.evaluation.api.dto;

import java.time.Instant;
import java.util.UUID;

public record EvaluationHistoryView(
        UUID id,
        String action,
        String fromStatus,
        String toStatus,
        String comment,
        UUID actorId,
        Instant occurredAt) {
}
