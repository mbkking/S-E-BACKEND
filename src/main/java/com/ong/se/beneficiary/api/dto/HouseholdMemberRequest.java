// DTO HouseholdMemberRequest du module M8.
package com.ong.se.beneficiary.api.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record HouseholdMemberRequest(@NotNull UUID beneficiaryId, String relationship, LocalDate startDate) {
}
