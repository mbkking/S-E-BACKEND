// DTO CorrectiveActionView du module M5.
package com.ong.se.execution.api.dto;
import java.time.Instant; import java.time.LocalDate; import java.util.List; import java.util.UUID;
public record CorrectiveActionView(UUID id, UUID projectId, UUID activityId, UUID riskId, String reason, String actionDescription, UUID ownerId, LocalDate dueDate, String priority, String status, UUID createdBy, Instant closedAt, String closeComment, List<UUID> closeEvidence, Instant createdAt, Instant updatedAt) {}
