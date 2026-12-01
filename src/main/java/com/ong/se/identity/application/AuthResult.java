// Classe Java AuthResult du backend S&E.
package com.ong.se.identity.application;

public record AuthResult(Status status, TokenBundle tokens) {

	public enum Status {
		 SUCCESS,
		 REJECTED,
		 RATE_LIMITED
	}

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
