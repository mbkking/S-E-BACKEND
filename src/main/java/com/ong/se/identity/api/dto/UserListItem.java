package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Élément de liste de {@code GET /users} (E6, U-01) : aucun secret, aucun hash.
 *
 * @param id                 identifiant
 * @param email              adresse normalisée (N-07)
 * @param firstName          prénom
 * @param lastName           nom
 * @param active             compte actif
 * @param mustChangePassword changement de mot de passe imposé (B-04)
 * @param lastLoginAt        dernière connexion réussie
 */
public record UserListItem(UUID id, String email, String firstName, String lastName, boolean active,
		boolean mustChangePassword, Instant lastLoginAt) {
}
