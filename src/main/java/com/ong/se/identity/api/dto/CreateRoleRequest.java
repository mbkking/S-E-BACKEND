package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Création de rôle personnalisé (E6, U-06, B-07) : le rôle créé n'est jamais
 * un rôle système ; les permissions sont posées séparément par
 * {@code PUT /roles/{roleId}/permissions}.
 *
 * @param code        code unique, normalisé en majuscules (B-13)
 * @param name        libellé
 * @param description description facultative
 */
public record CreateRoleRequest(
		@NotBlank @Size(max = 40) String code,
		@NotBlank @Size(max = 100) String name,
		@Size(max = 500) String description) {
}
