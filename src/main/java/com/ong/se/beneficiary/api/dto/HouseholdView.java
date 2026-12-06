// DTO HouseholdView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.time.Instant;
import java.util.UUID;

public record HouseholdView(
        UUID id,
        String householdCode,
        String headName,
        UUID headBeneficiaryId,
        UUID villageId,
        String status,
        long size,
        String notes,
        Instant createdAt,
        Instant updatedAt,
        boolean nominativeRestricted) {
}
