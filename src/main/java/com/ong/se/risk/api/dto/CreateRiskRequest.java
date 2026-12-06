// DTO CreateRiskRequest du module M9.
package com.ong.se.risk.api.dto;
import java.time.Instant; import java.util.UUID;
import jakarta.validation.constraints.Max; import jakarta.validation.constraints.Min; import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
public record CreateRiskRequest(@NotNull UUID projectId, String code, @NotBlank String title, String category, String description, String origin, UUID zoneId, Instant identifiedAt, @Min(1) @Max(5) int probability, @Min(1) @Max(5) int impact, UUID ownerId, String status, UUID activityId, UUID resultId, UUID correctiveActionId, UUID residualRiskId) {}
