// DTO CreateEvaluationRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateEvaluationRequest(
        @NotNull UUID projectId,
        @NotBlank String type,
        @NotBlank String title,
        String objective,
        String methodology,
        LocalDate plannedStart,
        LocalDate plannedEnd,
        LocalDate actualStart,
        LocalDate actualEnd,
        UUID leadEvaluatorId,
        String scope) {
}
