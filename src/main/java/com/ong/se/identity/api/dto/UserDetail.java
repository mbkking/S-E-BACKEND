package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Fiche utilisateur de {@code GET /users/{userId}} et des commandes de cycle de
 * vie (E6, U-02/U-03) : profil, état du compte, affectations et permissions
 * effectives. Aucun secret (hash, jeton, empreinte) n'est exposé.
 *
 * @param id                  identifiant
 * @param email               adresse normalisée (N-07)
 * @param firstName           prénom
 * @param lastName            nom
 * @param phone               téléphone, peut être absent
 * @param active              compte actif
 * @param mustChangePassword  changement imposé (B-04)
 * @param lockedUntil         verrouillage temporaire éventuel
 * @param failedLoginAttempts compteur d'échecs
 * @param lastLoginAt         dernière connexion réussie
 * @param passwordChangedAt   dernière modification du mot de passe
 * @param createdAt           date de création
 * @param version             version d'optimistic locking (If-Match → 409)
 * @param roles               affectations de rôle et périmètre
 * @param permissions         union des permissions des rôles affectés (N-06)
 */
public record UserDetail(UUID id, String email, String firstName, String lastName, String phone, boolean active,
		boolean mustChangePassword, Instant lockedUntil, int failedLoginAttempts, Instant lastLoginAt,
		Instant passwordChangedAt, Instant createdAt, long version, List<AssignmentView> roles,
		List<String> permissions) {
}
