// DTO DuplicateSignalRequest du module M8 : signalement manuel d un doublon.
package com.ong.se.beneficiary.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record DuplicateSignalRequest(@NotNull UUID beneficiaryId, @NotNull UUID candidateBeneficiaryId, String note) {
}
