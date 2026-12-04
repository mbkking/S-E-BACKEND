// DTO UpdateEvaluationRequest du module M7.
package com.ong.se.evaluation.api.dto;
import java.time.LocalDate; import java.util.UUID;
public record UpdateEvaluationRequest(String type, String title, LocalDate plannedStart, LocalDate plannedEnd, UUID leadEvaluatorId, String scope, String status) {}
