// Classe Java ResetPasswordRequest du backend S&E.
package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(@NotBlank @Size(max = 512) String token,

		@NotBlank @Size(max = 200) String newPassword) {
}
