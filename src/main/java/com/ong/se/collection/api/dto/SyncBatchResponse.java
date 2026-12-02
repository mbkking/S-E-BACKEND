// DTO SyncBatchResponse du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.*; import java.util.UUID;
public record SyncBatchResponse(UUID clientUuid, String status, UUID serverId, Instant serverReceivedAt, List<String> errors) {}
