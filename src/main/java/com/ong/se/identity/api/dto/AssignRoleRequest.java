package com.ong.se.identity.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotNull;

/**
 * Affectation de rôle à un utilisateur (E6, U-04) : rôle exigé, organisation
 * facultative (défaut : organisation de l'utilisateur cible), périmètre projet
 * et au plus un niveau géographique (B-02/B-03).
 *
 * @param roleId        rôle à affecter
 * @param organizationId organisation de l'affectation (défaut : celle du compte)
 * @param projectId     périmètre projet éventuel
 * @param regionId      niveau : région
 * @param departmentId  niveau : département
 * @param communeId     niveau : commune
 * @param villageId     niveau : village
 */
public record AssignRoleRequest(
		@NotNull UUID roleId,
		UUID organizationId,
		UUID projectId,
		UUID regionId,
		UUID departmentId,
		UUID communeId,
		UUID villageId) {
}
