// DTO BeneficiaryView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record BeneficiaryView(
        UUID id,
        String status,
        String fullName,
        LocalDate birthDate,
        Integer ageYears,
        String gender,
        String phone,
        String nationalIdRef,
        UUID villageId,
        String vulnerabilityCategory,
        String vulnerabilityNotes,
        UUID mergedIntoId,
        Instant createdAt,
        Instant updatedAt,
        boolean nominativeRestricted,
        boolean sensitiveRestricted) {
}
