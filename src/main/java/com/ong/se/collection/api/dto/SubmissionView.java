// DTO SubmissionView du module M4.
package com.ong.se.collection.api.dto;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
public record SubmissionView(UUID id, UUID projectId, UUID formId, UUID formVersionId, UUID clientUuid, UUID deviceId, String status,
 BigDecimal latitude, BigDecimal longitude, Instant clientCreatedAt, Instant submittedAt, UUID submittedBy, UUID createdBy,
 UUID assignedTo, UUID zoneId, LocalDate collectionDate, String respondentType, String respondentRef, UUID beneficiaryId,
 String latestPayloadJson, int latestVersionNumber, Instant createdAt, Instant updatedAt) {}
