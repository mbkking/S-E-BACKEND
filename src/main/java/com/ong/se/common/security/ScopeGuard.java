// Classe Java ScopeGuard du backend S&E.
package com.ong.se.common.security;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ScopeGuard {

	void requireOrganization(UUID userId, UUID organizationId);

	void requireProject(UUID userId, UUID projectId);

	void requireZone(UUID userId, ZoneScope zone);

	/**
	 * Restriction inter-projets : si toutes les affectations de l utilisateur
	 * portent un projet, seuls ces projets sont accessibles. Un resultat vide
	 * signifie que l utilisateur dispose d une portee organisation.
	 */
	default Optional<Set<UUID>> projectRestriction(UUID userId) {
		return Optional.empty();
	}
}
