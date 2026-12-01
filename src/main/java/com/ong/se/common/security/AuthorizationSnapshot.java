package com.ong.se.common.security;

import java.util.Set;

/**
 * Instantané d'autorisation d'un utilisateur : version d'autorisation (N-06) et
 * union des permissions effectives de ses affectations de rôle.
 *
 * <p>Produit par {@link PermissionEvaluator} avec une courte durée de vie en
 * cache. La version est comparée à celle portée par l'access token : tout
 * écart signifie que les rôles ou affectations ont changé depuis l'émission du
 * jeton.</p>
 *
 * @param authzVersion   valeur courante de {@code users.authz_version}
 * @param permissions    codes de permissions effectifs, non modifiables
 */
public record AuthorizationSnapshot(long authzVersion, Set<String> permissions) {

	public AuthorizationSnapshot {
		permissions = Set.copyOf(permissions);
	}
}
