// DTO QuestionResponseRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.math.BigDecimal;
import java.util.List;

public record QuestionResponseRequest(
        String responseText,
        BigDecimal responseValue,
        List<String> responseOptions,
        String responseJustification) {
}
