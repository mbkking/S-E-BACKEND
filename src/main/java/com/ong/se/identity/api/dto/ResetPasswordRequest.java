package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Réinitialisation par jeton usage unique (A-05). Le jeton est comparé sous
 * forme d'empreinte SHA-256 ; le nouveau mot de passe suit la politique N-01.
 */
public record ResetPasswordRequest(@NotBlank @Size(max = 512) String token,

		@NotBlank @Size(max = 200) String newPassword) {
}
