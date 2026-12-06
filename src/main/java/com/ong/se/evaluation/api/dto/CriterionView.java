// DTO CriterionView du module M7.
package com.ong.se.evaluation.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CriterionView(
        UUID id,
        UUID evaluationId,
        String criterion,
        String analysis,
        String rating,
        BigDecimal ratingValue,
        BigDecimal weight,
        String verificationSource,
        String justification) {
}
