package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Profil de l'utilisateur connecté ({@code GET /auth/me}, A-07) : profil,
 * rôles avec leur périmètre d'affectation et permissions issues des rôles.
 *
 * <p>Les permissions exposées sont l'<strong>union des permissions des rôles
 * affectés</strong> : le filtrage contextuel par périmètre (organisation, projet,
 * zone) arrive en E5 avec {@code PermissionEvaluator} / {@code ScopeGuard}. Le
 * périmètre de chaque affectation est néanmoins exposé pour permettre au client
 * de comprendre l'étendue des droits.</p>
 *
 * @param id identifiant public
 * @param email adresse en minuscules (N-07)
 * @param firstName prénom
 * @param lastName nom
 * @param phone téléphone, peut être absent
 * @param active compte actif
 * @param mustChangePassword changement de mot de passe imposé (B-04)
 * @param lastLoginAt dernière connexion réussie
 * @param passwordChangedAt dernière modification du mot de passe
 * @param roles affectations de rôle et leur périmètre
 * @param permissions codes de permissions issus des rôles affectés
 */
public record MeResponse(UUID id, String email, String firstName, String lastName, String phone, boolean active,
		boolean mustChangePassword, Instant lastLoginAt, Instant passwordChangedAt, List<RoleView> roles,
		List<String> permissions) {

	/**
	 * @param code code du rôle (B-13)
	 * @param name libellé du rôle
	 * @param organizationId organisation de l'affectation
	 * @param projectId périmètre projet éventuel
	 * @param regionId niveau géographique régional éventuel
	 * @param departmentId niveau départemental éventuel
	 * @param communeId niveau communal éventuel
	 * @param villageId niveau village éventuel
	 * @param assignedAt date d'affectation
	 */
	public record RoleView(String code, String name, UUID organizationId, UUID projectId, UUID regionId,
			UUID departmentId, UUID communeId, UUID villageId, Instant assignedAt) {
	}
}
