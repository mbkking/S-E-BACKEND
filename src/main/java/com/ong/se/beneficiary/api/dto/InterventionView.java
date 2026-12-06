// DTO InterventionView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record InterventionView(
        UUID id,
        UUID projectId,
        UUID beneficiaryId,
        String beneficiaryName,
        UUID householdId,
        String householdCode,
        UUID activityId,
        String type,
        String directIndirect,
        LocalDate occurredAt,
        UUID zoneId,
        BigDecimal quantity,
        String unit,
        String status,
        List<UUID> evidenceDocumentIds,
        UUID responsibleUserId,
        UUID createdBy,
        Instant submittedAt,
        Instant validatedAt,
        UUID validatedBy,
        String rejectionReason,
        Instant createdAt,
        Instant updatedAt,
        boolean nominativeRestricted) {
}
