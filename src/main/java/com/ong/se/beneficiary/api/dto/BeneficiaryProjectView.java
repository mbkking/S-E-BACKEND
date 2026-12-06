// DTO BeneficiaryProjectView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record BeneficiaryProjectView(
        UUID id,
        UUID beneficiaryId,
        UUID projectId,
        String directIndirect,
        String status,
        String beneficiaryType,
        String category,
        UUID zoneId,
        LocalDate exitDate,
        String notes,
        Instant registeredAt,
        Instant updatedAt) {
}
