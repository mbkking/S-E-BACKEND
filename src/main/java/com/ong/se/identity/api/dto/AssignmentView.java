// Classe Java AssignmentView du backend S&E.
package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

public record AssignmentView(UUID assignmentId, UUID roleId, String roleCode, String roleName, UUID organizationId,
		UUID projectId, UUID regionId, UUID departmentId, UUID communeId, UUID villageId, Instant assignedAt) {
}
