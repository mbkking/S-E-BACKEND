// Classe Java UserListItem du backend S&E.
package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

public record UserListItem(UUID id, String email, String firstName, String lastName, boolean active,
		boolean mustChangePassword, Instant lastLoginAt) {
}
