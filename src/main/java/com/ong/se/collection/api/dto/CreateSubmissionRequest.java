// DTO CreateSubmissionRequest du module M4.
package com.ong.se.collection.api.dto;
import java.math.BigDecimal; import java.time.Instant; import java.util.UUID;
import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Size;
public record CreateSubmissionRequest(@NotNull UUID formId, @NotNull UUID clientUuid, UUID deviceId, @NotNull UUID formVersionId,
 @Size(max=200000) String payloadJson, BigDecimal latitude, BigDecimal longitude, Instant clientCreatedAt) {}
