// DTO ProgressView du module M5.
package com.ong.se.execution.api.dto;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.List; import java.util.UUID;
public record ProgressView(UUID id, UUID projectId, UUID activityId, BigDecimal quantityCompleted, String unit, LocalDate reportedAt, String comment, String status, UUID reportedBy, UUID validatedBy, Instant validatedAt, List<UUID> evidenceDocumentIds, UUID correctiveOfProgressId, int versionNumber, Instant createdAt) {}
