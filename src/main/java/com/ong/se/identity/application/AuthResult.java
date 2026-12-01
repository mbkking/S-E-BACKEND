package com.ong.se.identity.application;

/**
 * Résultat d'une opération d'authentification.
 *
 * <p>Les échecs sont neutralisés côté API : le contrôleur ne distingue jamais
 * « email inconnu », « mot de passe incorrect », « compte désactivé » ou
 * « compte verrouillé ». Le motif précis n'est conservé que dans l'audit et le
 * journal de tentatives.</p>
 *
 * @param status issue de l'opération
 * @param tokens jetons renvoyés uniquement en cas de succès
 */
public record AuthResult(Status status, TokenBundle tokens) {

	public enum Status {
		/** Connexion ou rotation réussie. */ SUCCESS,
		/** Identifiants, compte ou jeton invalide (réponse 401 neutre). */ REJECTED,
		/** Fenêtre de rate limiting dépassée (réponse 429). */ RATE_LIMITED
	}

	/**
	 * @param accessToken jeton JWT court
	 * @param refreshToken jeton opaque de rafraîchissement
	 * @param expiresIn durée de vie de l'access token en secondes
	 * @param userId identifiant de l'utilisateur
	 * @param fullName nom affiché
	 * @param roles codes de rôles effectifs
	 */
	public record TokenBundle(String accessToken, String refreshToken, long expiresIn, java.util.UUID userId,
			String fullName, java.util.List<String> roles) {
	}

	public static AuthResult success(TokenBundle tokens) {
		return new AuthResult(Status.SUCCESS, tokens);
	}

	public static AuthResult rejected() {
		return new AuthResult(Status.REJECTED, null);
	}

	public static AuthResult rateLimited() {
		return new AuthResult(Status.RATE_LIMITED, null);
	}
}
