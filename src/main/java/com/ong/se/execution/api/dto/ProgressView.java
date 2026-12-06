// DTO ProgressView du module M5.
package com.ong.se.execution.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.List; import java.util.UUID;
@Schema(description = "Avancement d'activité")
public record ProgressView(@Schema(description="Identifiant") UUID id, UUID projectId, UUID activityId,
        BigDecimal quantityCompleted, String unit, LocalDate reportedAt, String comment,
        @Schema(description="DRAFT|SUBMITTED|VALIDATED|REJECTED") String status, UUID reportedBy, UUID validatedBy,
        Instant validatedAt, List<UUID> evidenceDocumentIds, UUID correctiveOfProgressId,
        @Schema(description="Numéro de version") int versionNumber, Instant createdAt, Instant submittedAt,
        String decisionComment) {}
