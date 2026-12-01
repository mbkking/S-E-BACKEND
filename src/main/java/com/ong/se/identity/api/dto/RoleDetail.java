package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Détail d'un rôle (E6, U-06/U-07) : permissions incluses pour
 * {@code GET /roles/{roleId}}.
 *
 * @param id          identifiant
 * @param code        code stable (B-13)
 * @param name        libellé
 * @param description description
 * @param system      rôle système protégé (B-07/N-08) : ni libellé ni permissions modifiables
 * @param permissions codes des permissions du rôle
 * @param createdAt   date de création
 * @param version     version d'optimistic locking (If-Match → 409)
 */
public record RoleDetail(UUID id, String code, String name, String description, boolean system,
		List<String> permissions, Instant createdAt, long version) {
}
