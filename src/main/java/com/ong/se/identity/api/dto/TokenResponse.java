// Classe Java TokenResponse du backend S&E.
package com.ong.se.identity.api.dto;

import java.util.List;
import java.util.UUID;

public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn,
		UserSummary user) {

	public record UserSummary(UUID id, String fullName, List<String> roles) {
	}
}
