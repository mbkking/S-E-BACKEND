// DTO StatusUpdateRequest du module M8.
package com.ong.se.beneficiary.api.dto;

import jakarta.validation.constraints.NotBlank;

public record StatusUpdateRequest(@NotBlank String status, String reason) {
}
