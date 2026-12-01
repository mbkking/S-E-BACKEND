// Classe Java PermissionEvaluator du backend S&E.
package com.ong.se.common.security;

import java.util.UUID;

public interface PermissionEvaluator {

	AuthorizationSnapshot snapshotOf(UUID userId);

	default boolean hasPermission(UUID userId, String permission) {
		AuthorizationSnapshot snapshot = snapshotOf(userId);
		return snapshot != null && snapshot.permissions().contains(permission);
	}

	void invalidate(UUID userId);
}
