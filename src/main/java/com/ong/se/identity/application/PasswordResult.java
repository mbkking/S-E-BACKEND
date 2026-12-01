package com.ong.se.identity.application;

/**
 * Issue d'un flux de mot de passe (E4) : récupération, réinitialisation et
 * changement. Comme pour {@link AuthResult}, l'échec est retourné — jamais levé
 * depuis la méthode transactionnelle — afin que les écritures d'audit soient
 * engagées avant que le contrôleur ne produise la réponse d'erreur.
 *
 * @param status issue du flux
 */
public record PasswordResult(Status status) {

	public enum Status {
		/** Opération réussie (200). */ SUCCESS,
		/** Refus neutre (401) : jeton ou identifiants invalides. */ REJECTED,
		/** Fenêtre de rate limiting dépassée (429). */ RATE_LIMITED,
		/** Aucun canal d'email configuré (503), avant toute lecture de base. */ MAIL_UNAVAILABLE
	}

	public static PasswordResult success() {
		return new PasswordResult(Status.SUCCESS);
	}

	public static PasswordResult rejected() {
		return new PasswordResult(Status.REJECTED);
	}

	public static PasswordResult rateLimited() {
		return new PasswordResult(Status.RATE_LIMITED);
	}

	public static PasswordResult mailUnavailable() {
		return new PasswordResult(Status.MAIL_UNAVAILABLE);
	}
}
