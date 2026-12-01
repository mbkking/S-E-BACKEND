package com.ong.se.identity.infrastructure.mail;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Paramètres d'envoi d'email (E4). Aucun secret n'est journalisé : le mot de
 * passe SMTP n'apparaît que dans la configuration d'environnement.
 *
 * <p>L'envoi n'est considéré disponible que si l'activation est posée
 * <strong>et</strong> si l'hôte et l'URL de réinitialisation sont renseignés :
 * sans canal, {@code POST /auth/forgot-password} refuse avant toute lecture de
 * base afin de garder une réponse neutre identique pour un compte connu ou
 * inconnu.</p>
 */
@ConfigurationProperties(prefix = "app.mail")
public class MailProperties {

	/** Activation explicite de l'envoi d'email. */
	private boolean enabled = false;

	/** Hôte SMTP. */
	private String host = "";

	/** Port SMTP. */
	private int port = 587;

	/** Utilisateur SMTP (souvent vide). */
	private String username = "";

	/** Mot de passe SMTP — jamais committé, jamais journalisé. */
	private String password = "";

	/** Expéditeur. */
	private String from = "";

	/** URL de base du front pour construire le lien de réinitialisation. */
	private String resetBaseUrl = "";

	/**
	 * @return {@code true} si un canal d'envoi réel est configuré
	 */
	public boolean isSendable() {
		return enabled && host != null && !host.isBlank() && resetBaseUrl != null && !resetBaseUrl.isBlank();
	}

	public boolean isEnabled() {
		return enabled;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public String getHost() {
		return host;
	}

	public void setHost(String host) {
		this.host = host;
	}

	public int getPort() {
		return port;
	}

	public void setPort(int port) {
		this.port = port;
	}

	public String getUsername() {
		return username;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getFrom() {
		return from;
	}

	public void setFrom(String from) {
		this.from = from;
	}

	public String getResetBaseUrl() {
		return resetBaseUrl;
	}

	public void setResetBaseUrl(String resetBaseUrl) {
		this.resetBaseUrl = resetBaseUrl;
	}
}
