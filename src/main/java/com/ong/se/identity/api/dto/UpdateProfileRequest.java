// DTO de modification du profil personnel de l'utilisateur courant.
package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.Size;

/**
 * Champs personnels modifiables par l'utilisateur lui-meme. L'email, le mot de
 * passe et les habilitations ne passent jamais par cet endpoint.
 */
public record UpdateProfileRequest(
		@Size(max = 100) String firstName,
		@Size(max = 100) String lastName,
		@Size(max = 30) String phone
) {
}
