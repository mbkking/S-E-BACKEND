// Classe Java AuthorizationSnapshot du backend S&E.
package com.ong.se.common.security;

import java.util.Set;

public record AuthorizationSnapshot(long authzVersion, Set<String> permissions) {

	public AuthorizationSnapshot {
		permissions = Set.copyOf(permissions);
	}
}
