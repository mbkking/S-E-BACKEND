// DTO CreateHouseholdRequest du module M8.
package com.ong.se.beneficiary.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.Size;

public record CreateHouseholdRequest(
        @Size(max = 100) String householdCode,
        @Size(max = 255) String headName,
        UUID headBeneficiaryId,
        UUID villageId,
        String notes) {
}
