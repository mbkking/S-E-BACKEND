// DTO FieldMissionView (A1.5).
package com.ong.se.execution.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FieldMissionView(UUID id, UUID projectId, UUID agentUserId, UUID responsibleUserId, String title,
        String objective, UUID zoneId, String location, Instant plannedStart, Instant plannedEnd, String program,
        String status, String report, String findings, List<UUID> teamUserIds, List<UUID> evidenceDocumentIds,
        Instant actualStart, Instant actualEnd, UUID validatedBy, Instant validatedAt, String validationComment,
        Instant createdAt, Instant updatedAt) {}
