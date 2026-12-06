// DTO ResolveDuplicateRequest du module M8.
package com.ong.se.beneficiary.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;

public record ResolveDuplicateRequest(@NotBlank String decision, String note, UUID survivorId) {
}
