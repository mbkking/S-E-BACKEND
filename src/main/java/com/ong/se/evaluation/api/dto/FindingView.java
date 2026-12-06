// DTO FindingView du module M7.
package com.ong.se.evaluation.api.dto;

import java.util.UUID;

public record FindingView(
        UUID id,
        UUID evaluationId,
        String criterion,
        UUID questionId,
        String findingText,
        String description,
        String analysis,
        String source,
        String importance,
        UUID recommendationId) {
}
