// Classe Java PasswordResult du backend S&E.
package com.ong.se.identity.application;

public record PasswordResult(Status status) {

	public enum Status {
		 SUCCESS,
		 REJECTED,
		 RATE_LIMITED,
		 MAIL_UNAVAILABLE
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
