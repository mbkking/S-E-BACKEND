// DTO FindingRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

public record FindingRequest(
        String criterion,
        UUID questionId,
        @NotBlank String findingText,
        String description,
        String analysis,
        String source,
        String importance) {
}
