// DTO FieldMissionStatusRequest (A1.5).
package com.ong.se.execution.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FieldMissionStatusRequest(String status, String report, String findings, Instant actualStart,
        Instant actualEnd, List<UUID> evidenceDocumentIds) {}
