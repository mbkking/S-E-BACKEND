// DTO EvaluationEvaluatorRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record EvaluationEvaluatorRequest(@NotNull UUID userId, String role) {
}
