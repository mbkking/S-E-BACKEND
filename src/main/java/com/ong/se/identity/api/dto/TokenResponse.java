package com.ong.se.identity.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Réponse de connexion (Catalogue p. 7) : access token court, refresh token
 * opaque et résumé de l'utilisateur. Aucun hash ni secret n'est exposé.
 *
 * @param accessToken jeton JWT court à transmettre en {@code Authorization}
 * @param refreshToken jeton opaque de rafraîchissement (body JSON, B-05)
 * @param tokenType schéma d'authentification, toujours {@code Bearer}
 * @param expiresIn durée de vie de l'access token en secondes
 * @param user résumé de l'utilisateur connecté
 */
public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn,
		UserSummary user) {

	/**
	 * @param id identifiant public de l'utilisateur
	 * @param fullName nom affiché
	 * @param roles codes de rôles effectifs
	 */
	public record UserSummary(UUID id, String fullName, List<String> roles) {
	}
}
