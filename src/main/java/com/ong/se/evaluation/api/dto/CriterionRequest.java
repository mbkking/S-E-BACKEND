// DTO CriterionRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;

public record CriterionRequest(
        @NotBlank String criterion,
        String analysis,
        String rating,
        BigDecimal ratingValue,
        BigDecimal weight,
        String verificationSource,
        String justification) {
}
