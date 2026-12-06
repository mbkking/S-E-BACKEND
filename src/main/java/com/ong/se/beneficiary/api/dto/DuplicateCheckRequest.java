// DTO DuplicateCheckRequest du module M8.
package com.ong.se.beneficiary.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record DuplicateCheckRequest(UUID beneficiaryId, UUID projectId, Candidate candidate) {
    public record Candidate(
            String fullName,
            LocalDate birthDate,
            Integer ageYears,
            String gender,
            String phone,
            String nationalIdRef,
            UUID householdId,
            UUID villageId) {
    }
}
