// DTO SyncBatchRequest du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.*;
import java.util.UUID;
import jakarta.validation.Valid; import jakarta.validation.constraints.DecimalMax; import jakarta.validation.constraints.DecimalMin; import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Size;
public record SyncBatchRequest(@NotNull UUID deviceId, @NotNull @Size(min=1, max=200) @Valid List<SyncItem> items) {
 public record SyncItem(@NotNull UUID clientUuid, @NotNull UUID formId, @NotNull UUID formVersionId, @NotNull UUID projectId, Instant clientCreatedAt,
  @Size(max=200000) String payloadJson,
  @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
  @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude) {}
}
