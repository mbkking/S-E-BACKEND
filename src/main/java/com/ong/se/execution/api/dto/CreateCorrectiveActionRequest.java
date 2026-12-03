// DTO CreateCorrectiveActionRequest du module M5.
package com.ong.se.execution.api.dto;
import java.time.LocalDate; import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
public record CreateCorrectiveActionRequest(@NotNull UUID projectId, UUID activityId, UUID riskId, @NotBlank String reason, @NotBlank String actionDescription, UUID ownerId, LocalDate dueDate, String priority) {}
