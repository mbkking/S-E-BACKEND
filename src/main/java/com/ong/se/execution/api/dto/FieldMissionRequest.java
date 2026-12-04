// DTO FieldMissionRequest (A1.5).
package com.ong.se.execution.api.dto;
import java.time.Instant; import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
public record FieldMissionRequest(@NotNull UUID projectId, UUID agentUserId, @NotBlank String title, String objective, String location, Instant plannedStart, Instant plannedEnd, String status, String report) {}
