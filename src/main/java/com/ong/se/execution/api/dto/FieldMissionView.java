// DTO FieldMissionView (A1.5).
package com.ong.se.execution.api.dto;
import java.time.Instant; import java.util.UUID;
public record FieldMissionView(UUID id, UUID projectId, UUID agentUserId, String title, String objective, String location, Instant plannedStart, Instant plannedEnd, String status, String report, Instant createdAt, Instant updatedAt) {}
