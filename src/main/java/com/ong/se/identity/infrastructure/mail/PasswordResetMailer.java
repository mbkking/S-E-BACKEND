package com.ong.se.identity.infrastructure.mail;

/**
 * Canal de livraison hors bande du jeton de réinitialisation (A-04/A-05).
 *
 * <p>Le jeton en clair ne quitte jamais la couche applicative par un log : il
 * est transmis au transport email uniquement. La couche de test remplace ce par
 * un enregistreur qui ne retient que le destinataire et le jeton en mémoire
 * vivante.</p>
 */
public interface PasswordResetMailer {

	/**
	 * @return {@code true} si un canal d'envoi réel est disponible ; sinon
	 * l'endpoint de récupération répond 503 avant toute lecture de base
	 */
	boolean isSendable();

	/**
	 * Envoie le lien de réinitialisation à l'utilisateur.
	 *
	 * @param toEmail destinataire
	 * @param rawToken jeton en clair, usage unique, jamais journalisé
	 * @throws RuntimeException si l'envoi échoue
	 */
	void sendResetLink(String toEmail, String rawToken);
}
