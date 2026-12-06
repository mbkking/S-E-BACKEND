// DTO BeneficiaryProjectRequest du module M8 : inscription initiale.
package com.ong.se.beneficiary.api.dto;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record BeneficiaryProjectRequest(
        @NotNull UUID projectId,
        @NotBlank String directIndirect,
        String beneficiaryType,
        String category,
        UUID zoneId,
        LocalDate registrationDate,
        String notes) {
}
