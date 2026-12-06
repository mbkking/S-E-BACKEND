// DTO CreateCorrectiveActionRequest du module M5.
package com.ong.se.execution.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate; import java.util.List; import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Size;
@Schema(description = "Création action corrective")
public record CreateCorrectiveActionRequest(@NotNull UUID projectId, UUID activityId, UUID riskId, UUID recommendationId,
        @NotBlank @Size(max=2000) String reason, @Size(max=5000) String cause,
        @NotBlank @Size(max=5000) String actionDescription, UUID ownerId, LocalDate dueDate,
        @Schema(description="LOW|MEDIUM|HIGH|CRITICAL") String priority, List<UUID> evidenceDocumentIds) {}
