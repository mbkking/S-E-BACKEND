// DTO SyncStatusView du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.UUID;
public record SyncStatusView(UUID deviceId, UUID clientUuid, String status, UUID submissionId, Instant createdAt, String message) {}
