// Classe Java AssignRoleRequest du backend S&E.
package com.ong.se.identity.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record AssignRoleRequest(
		@NotNull UUID roleId,
		UUID organizationId,
		UUID projectId,
		UUID regionId,
		UUID departmentId,
		UUID communeId,
		UUID villageId) {
}
