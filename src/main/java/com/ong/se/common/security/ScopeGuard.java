// Classe Java ScopeGuard du backend S&E.
package com.ong.se.common.security;

import java.util.UUID;

public interface ScopeGuard {

	void requireOrganization(UUID userId, UUID organizationId);

	void requireProject(UUID userId, UUID projectId);

	void requireZone(UUID userId, ZoneScope zone);
}
