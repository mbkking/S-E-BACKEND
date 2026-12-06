// DTO QuestionRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.math.BigDecimal;
import java.util.List;

import jakarta.validation.constraints.NotBlank;

public record QuestionRequest(
        @NotBlank String questionText,
        String criterion,
        String responseType,
        List<String> options,
        BigDecimal weight,
        Boolean required,
        String verificationSource,
        String guidance) {
}
