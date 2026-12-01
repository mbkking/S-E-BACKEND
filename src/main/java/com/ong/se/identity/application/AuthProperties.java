package com.ong.se.identity.application;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Paramètres d'authentification (E3). Les durées suivent la décision N-02 du
 * cadrage : access token court, refresh token glissant, verrouillage temporaire
 * après échecs répétés, rate limiting sur login et refresh (A-10).
 */
@ConfigurationProperties(prefix = "app.auth")
public class AuthProperties {

	/** Durée de vie du refresh token glissant (N-02 : 30 jours). */
	private Duration refreshTokenTtl = Duration.ofDays(30);

	/** Durée de vie du jeton de réinitialisation (N-02 : 30 minutes). */
	private Duration resetTokenTtl = Duration.ofMinutes(30);

	/** Nombre d'échecs consécutifs avant verrouillage temporaire (A-11). */
	private int maxFailedAttempts = 5;

	/** Durée du verrouillage temporaire après dépassement du seuil. */
	private Duration lockDuration = Duration.ofMinutes(15);

	/** Fenêtre glissante des tentatives de login par identifiant + IP. */
	private RateLimit login = new RateLimit(10, Duration.ofMinutes(5));

	/** Fenêtre glissante des tentatives de refresh par jeton + IP. */
	private RateLimit refresh = new RateLimit(30, Duration.ofMinutes(5));

	/** Fenêtre glissante des demandes de récupération (A-10) par identifiant + IP. */
	private RateLimit forgot = new RateLimit(5, Duration.ofMinutes(15));

	/** Fenêtre glissante des tentatives de reset par jeton + IP (A-10). */
	private RateLimit reset = new RateLimit(5, Duration.ofMinutes(15));

	public Duration getRefreshTokenTtl() {
		return refreshTokenTtl;
	}

	public void setRefreshTokenTtl(Duration refreshTokenTtl) {
		this.refreshTokenTtl = refreshTokenTtl;
	}

	public Duration getResetTokenTtl() {
		return resetTokenTtl;
	}

	public void setResetTokenTtl(Duration resetTokenTtl) {
		this.resetTokenTtl = resetTokenTtl;
	}

	public int getMaxFailedAttempts() {
		return maxFailedAttempts;
	}

	public void setMaxFailedAttempts(int maxFailedAttempts) {
		this.maxFailedAttempts = maxFailedAttempts;
	}

	public Duration getLockDuration() {
		return lockDuration;
	}

	public void setLockDuration(Duration lockDuration) {
		this.lockDuration = lockDuration;
	}

	public RateLimit getLogin() {
		return login;
	}

	public void setLogin(RateLimit login) {
		this.login = login;
	}

	public RateLimit getRefresh() {
		return refresh;
	}

	public void setRefresh(RateLimit refresh) {
		this.refresh = refresh;
	}

	public RateLimit getForgot() {
		return forgot;
	}

	public void setForgot(RateLimit forgot) {
		this.forgot = forgot;
	}

	public RateLimit getReset() {
		return reset;
	}

	public void setReset(RateLimit reset) {
		this.reset = reset;
	}

	public static class RateLimit {

		private int maxAttempts;

		private Duration window;

		public RateLimit() {
		}

		public RateLimit(int maxAttempts, Duration window) {
			this.maxAttempts = maxAttempts;
			this.window = window;
		}

		public int getMaxAttempts() {
			return maxAttempts;
		}

		public void setMaxAttempts(int maxAttempts) {
			this.maxAttempts = maxAttempts;
		}

		public Duration getWindow() {
			return window;
		}

		public void setWindow(Duration window) {
			this.window = window;
		}
	}
}
