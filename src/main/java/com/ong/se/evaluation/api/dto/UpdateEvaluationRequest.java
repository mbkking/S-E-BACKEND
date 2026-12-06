// DTO UpdateEvaluationRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateEvaluationRequest(
        String type,
        String title,
        String objective,
        String methodology,
        LocalDate plannedStart,
        LocalDate plannedEnd,
        LocalDate actualStart,
        LocalDate actualEnd,
        UUID leadEvaluatorId,
        String scope,
        UUID reportDocumentId) {
}
