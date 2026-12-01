package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Affectation de rôle contextualisée exposée dans les fiches utilisateur
 * (E6, U-04/U-05) : identifiant de l'affectation (retrait par
 * {@code DELETE /users/{id}/roles/{assignmentId}}), rôle et périmètre.
 *
 * @param assignmentId   identifiant de l'affectation
 * @param roleId         identifiant du rôle
 * @param roleCode       code du rôle (B-13)
 * @param roleName       libellé du rôle
 * @param organizationId organisation obligatoire de l'affectation
 * @param projectId      périmètre projet éventuel (B-03)
 * @param regionId       niveau géographique : région (B-02)
 * @param departmentId   niveau géographique : département
 * @param communeId      niveau géographique : commune
 * @param villageId      niveau géographique : village
 * @param assignedAt     date d'affectation
 */
public record AssignmentView(UUID assignmentId, UUID roleId, String roleCode, String roleName, UUID organizationId,
		UUID projectId, UUID regionId, UUID departmentId, UUID communeId, UUID villageId, Instant assignedAt) {
}
