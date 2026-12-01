// Classe Java UserDetail du backend S&E.
package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record UserDetail(UUID id, String email, String firstName, String lastName, String phone, boolean active,
		boolean mustChangePassword, Instant lockedUntil, int failedLoginAttempts, Instant lastLoginAt,
		Instant passwordChangedAt, Instant createdAt, long version, List<AssignmentView> roles,
		List<String> permissions) {
}
