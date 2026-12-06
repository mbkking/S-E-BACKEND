// DTO CreateInterventionRequest du module M8.
package com.ong.se.beneficiary.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

public record CreateInterventionRequest(
        @NotNull UUID projectId,
        UUID beneficiaryId,
        UUID householdId,
        UUID activityId,
        @NotBlank @Size(max = 100) String type,
        @NotBlank String directIndirect,
        @NotNull LocalDate occurredAt,
        UUID zoneId,
        @PositiveOrZero BigDecimal quantity,
        @Size(max = 50) String unit,
        List<UUID> evidenceDocumentIds,
        UUID responsibleUserId) {
}
