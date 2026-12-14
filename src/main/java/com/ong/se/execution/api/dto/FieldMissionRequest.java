// DTO FieldMissionRequest (A1.5).
package com.ong.se.execution.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FieldMissionRequest(@NotNull UUID projectId, UUID agentUserId, UUID responsibleUserId,
        @NotBlank @Size(max = 255) String title, @Size(max = 5000) String objective, UUID zoneId,
        @Size(max = 255) String location, Instant plannedStart, Instant plannedEnd, @Size(max = 5000) String program,
        String status, @Size(max = 20000) String report, @Size(max = 20000) String findings, List<UUID> teamUserIds,
        List<UUID> evidenceDocumentIds, Instant actualStart, Instant actualEnd,
        /** B32 : champs a vider lors d'une modification (agentUserId, zoneId, location...). */
        List<String> clearFields) {}
