package com.ong.se.identity.api.dto;

import java.util.UUID;

/**
 * Élément de liste de {@code GET /roles} (E6, U-06).
 *
 * @param id          identifiant
 * @param code        code stable (B-13)
 * @param name        libellé
 * @param description description
 * @param system      rôle système protégé (B-07)
 */
public record RoleListItem(UUID id, String code, String name, String description, boolean system) {
}
