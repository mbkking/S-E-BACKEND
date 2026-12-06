// DTO QuestionView du module M7.
package com.ong.se.evaluation.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record QuestionView(
        UUID id,
        UUID evaluationId,
        String questionText,
        String criterion,
        String responseType,
        List<String> options,
        BigDecimal weight,
        boolean required,
        String verificationSource,
        String guidance,
        String responseText,
        BigDecimal responseValue,
        List<String> responseOptions,
        String responseJustification,
        UUID respondedBy,
        Instant respondedAt,
        boolean answered) {
}
