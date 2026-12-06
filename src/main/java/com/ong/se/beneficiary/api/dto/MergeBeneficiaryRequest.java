// DTO MergeBeneficiaryRequest du module M8.
package com.ong.se.beneficiary.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record MergeBeneficiaryRequest(@NotNull UUID survivorId, String reason) {
}
