// Classe Java MeResponse du backend S&E.
package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import com.ong.se.organization.api.dto.OrganizationView;

public record MeResponse(UUID id, String email, String firstName, String lastName, String phone, boolean active,
		boolean mustChangePassword, Instant lastLoginAt, Instant passwordChangedAt, OrganizationView organization,
		List<RoleView> roles, List<String> permissions) {

	public record RoleView(String code, String name, UUID organizationId, UUID projectId, UUID regionId,
			UUID departmentId, UUID communeId, UUID villageId, Instant assignedAt) {
	}
}
