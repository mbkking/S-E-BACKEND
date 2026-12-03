// DTO CorrectiveActionView du module M5.
package com.ong.se.execution.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant; import java.time.LocalDate; import java.util.List; import java.util.UUID;
@Schema(description = "Action corrective")
public record CorrectiveActionView(UUID id, UUID projectId, UUID activityId, UUID riskId, String reason, String actionDescription, UUID ownerId, LocalDate dueDate, @Schema(description="LOW|MEDIUM|HIGH|CRITICAL") String priority, @Schema(description="OPEN|IN_PROGRESS|DONE|CANCELLED") String status, UUID createdBy, Instant closedAt, String closeComment, List<UUID> closeEvidence, Instant createdAt, Instant updatedAt) {}
