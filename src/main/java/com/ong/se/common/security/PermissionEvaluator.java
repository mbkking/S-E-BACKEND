package com.ong.se.common.security;

import java.util.UUID;

/**
 * Port d'évaluation des permissions effectives (cadrage §5.2, N-06).
 *
 * <p>Implémenté côté feature {@code identity} à partir des affectations de
 * rôle. Le résultat est mis en cache pour une courte durée ; l'implémentation
 * expose une invalidation à appeler dès qu'un incrément de
 * {@code authz_version} est écrit.</p>
 *
 * <p>Refus par défaut : un utilisateur inconnu ou inactif renvoie
 * {@code null}, ce qui est traité comme une authentification refusée par la
 * chaîne de sécurité.</p>
 */
public interface PermissionEvaluator {

	/**
	 * @param userId identifiant de l'utilisateur
	 * @return l'instantané courant, ou {@code null} si l'utilisateur est
	 * inconnu ou inactif
	 */
	AuthorizationSnapshot snapshotOf(UUID userId);

	/**
	 * @return {@code true} si l'utilisateur possède effectivement la permission
	 * (refus par défaut sinon)
	 */
	default boolean hasPermission(UUID userId, String permission) {
		AuthorizationSnapshot snapshot = snapshotOf(userId);
		return snapshot != null && snapshot.permissions().contains(permission);
	}

	/**
	 * Invalide la cache d'autorisation d'un utilisateur. À appeler dès qu'une
	 * affectation de rôle ou une permission change (incrément de
	 * {@code authz_version}).
	 */
	void invalidate(UUID userId);
}
