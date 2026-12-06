// DTO CorrectiveActionUpdateView du module M5.
package com.ong.se.execution.api.dto;

import java.time.Instant; import java.util.List; import java.util.UUID;
public record CorrectiveActionUpdateView(UUID id, String updateType, String progressComment, Integer progressPercent,
        String status, List<UUID> evidenceDocumentIds, UUID createdBy, Instant createdAt) {}
