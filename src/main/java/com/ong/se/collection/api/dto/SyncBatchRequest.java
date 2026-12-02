// DTO SyncBatchRequest du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.*; import java.util.UUID;
import jakarta.validation.Valid; import jakarta.validation.constraints.NotNull;
public record SyncBatchRequest(UUID deviceId, @NotNull @Valid List<SyncItem> items) {
 public record SyncItem(@NotNull UUID clientUuid, @NotNull UUID formId, @NotNull UUID formVersionId, @NotNull UUID projectId, Instant clientCreatedAt, String payloadJson, Double latitude, Double longitude) {}
}
