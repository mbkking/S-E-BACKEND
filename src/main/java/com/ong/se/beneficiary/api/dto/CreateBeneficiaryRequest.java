// DTO CreateBeneficiaryRequest du module M8.
package com.ong.se.beneficiary.api.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateBeneficiaryRequest(
        @NotBlank @Size(max = 255) String fullName,
        LocalDate birthDate,
        @Min(0) @Max(150) Integer ageYears,
        @Size(max = 30) String gender,
        @Size(max = 50) String phone,
        @Size(max = 100) String nationalIdRef,
        UUID villageId,
        String vulnerabilityCategory,
        String vulnerabilityNotes) {
}
