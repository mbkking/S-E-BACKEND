// Classe Java AuthProperties du backend S&E.
package com.ong.se.identity.application;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.auth")
public class AuthProperties {
	private boolean mfaAdminRequired = false;
	public boolean isMfaAdminRequired(){ return mfaAdminRequired; }
	public void setMfaAdminRequired(boolean v){ this.mfaAdminRequired = v; }

	private Duration refreshTokenTtl = Duration.ofDays(30);

	private Duration resetTokenTtl = Duration.ofMinutes(30);

	private int maxFailedAttempts = 5;

	private Duration lockDuration = Duration.ofMinutes(15);

	private RateLimit login = new RateLimit(10, Duration.ofMinutes(5));

	private RateLimit refresh = new RateLimit(30, Duration.ofMinutes(5));

	private RateLimit forgot = new RateLimit(5, Duration.ofMinutes(15));

	private RateLimit reset = new RateLimit(5, Duration.ofMinutes(15));

	private RateLimit mfa = new RateLimit(5, Duration.ofMinutes(5));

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

	public RateLimit getMfa() {
		return mfa;
	}

	public void setMfa(RateLimit mfa) {
		this.mfa = mfa;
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
