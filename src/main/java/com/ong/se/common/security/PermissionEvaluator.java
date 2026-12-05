// Classe Java PermissionEvaluator du backend S&E.
package com.ong.se.common.security;

import java.util.UUID;

public interface PermissionEvaluator {

	AuthorizationSnapshot snapshotOf(UUID userId);

	/**
	 * Indique si la session portée par un access token est encore active pour
	 * l'utilisateur donné (non révoquée, non expirée et appartenant bien à cet
	 * utilisateur). Contrôle non mis en cache : une révocation doit être prise en
	 * compte immédiatement.
	 */
	boolean isSessionActive(UUID userId, UUID sessionId);

	default boolean hasPermission(UUID userId, String permission) {
		AuthorizationSnapshot snapshot = snapshotOf(userId);
		return snapshot != null && snapshot.permissions().contains(permission);
	}

	void invalidate(UUID userId);
}
