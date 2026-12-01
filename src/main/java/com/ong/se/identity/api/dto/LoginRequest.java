package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Requête de connexion (Catalogue p. 5 : {@code email}, {@code password},
 * {@code deviceInfo}). Le mot de passe n'est jamais journalisé.
 */
public record LoginRequest(

		@NotBlank @Email @Size(max = 320) String email,

		@NotBlank @Size(max = 200) String password,

		DeviceInfo deviceInfo) {

	/** Contexte appareil fourni par le client ; {@code label} est optionnel. */
	public record DeviceInfo(@Size(max = 100) String deviceId, @Size(max = 100) String label) {
	}
}
