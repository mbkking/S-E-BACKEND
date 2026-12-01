package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Changement de mot de passe par un utilisateur connecté (A-06) : l'ancien mot
 * de passe est toujours exigé, le nouveau suit la politique N-01.
 */
public record ChangePasswordRequest(@NotBlank @Size(max = 200) String currentPassword,

		@NotBlank @Size(max = 200) String newPassword) {
}
