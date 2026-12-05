// Classe Java AuthorizationSnapshot du backend S&E.
package com.ong.se.common.security;

import java.util.Set;

public record AuthorizationSnapshot(long authzVersion, Set<String> permissions, boolean mustChangePassword) {

	public AuthorizationSnapshot {
		permissions = Set.copyOf(permissions);
	}

	public AuthorizationSnapshot(long authzVersion, Set<String> permissions) {
		this(authzVersion, permissions, false);
	}
}
