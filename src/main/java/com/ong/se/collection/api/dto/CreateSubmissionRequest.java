// DTO CreateSubmissionRequest du module M4.
package com.ong.se.collection.api.dto;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import jakarta.validation.constraints.DecimalMax; import jakarta.validation.constraints.DecimalMin; import jakarta.validation.constraints.NotNull; import jakarta.validation.constraints.Size;
public record CreateSubmissionRequest(@NotNull UUID formId, @NotNull UUID clientUuid, UUID deviceId, @NotNull UUID formVersionId,
 @Size(max=200000) String payloadJson,
 @DecimalMin("-90.0") @DecimalMax("90.0") BigDecimal latitude,
 @DecimalMin("-180.0") @DecimalMax("180.0") BigDecimal longitude,
 Instant clientCreatedAt,
 UUID assignedTo, UUID zoneId, LocalDate collectionDate,
 @Size(max=30) String respondentType, @Size(max=255) String respondentRef, UUID beneficiaryId) {}
