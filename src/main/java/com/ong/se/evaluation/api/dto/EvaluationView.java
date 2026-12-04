// DTO EvaluationView du module M7.
package com.ong.se.evaluation.api.dto;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
public record EvaluationView(UUID id, UUID projectId, String type, String title, String status, LocalDate plannedStart, LocalDate plannedEnd, UUID leadEvaluatorId, String scope, Instant submittedAt, Instant approvedAt, Instant publishedAt, int versionNumber, Instant createdAt) {}
