// DTO HouseholdMemberView du module M8.
package com.ong.se.beneficiary.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record HouseholdMemberView(
        UUID id,
        UUID householdId,
        UUID beneficiaryId,
        String beneficiaryName,
        String relationship,
        LocalDate startDate,
        LocalDate endDate,
        boolean active,
        boolean nominativeRestricted) {
}
