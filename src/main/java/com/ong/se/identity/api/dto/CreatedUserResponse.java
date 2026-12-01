package com.ong.se.identity.api.dto;

import java.util.UUID;

/**
 * Charge utile du 201 de {@code POST /users} : le mot de passe temporaire n'est
 * exposé qu'une fois, à un administrateur authentifié, et n'est jamais journalisé.
 *
 * @param id                 identifiant du compte créé
 * @param email              adresse normalisée
 * @param temporaryPassword  mot de passe temporaire généré (B-04)
 * @param mustChangePassword changement imposé à la première connexion
 */
public record CreatedUserResponse(UUID id, String email, String temporaryPassword, boolean mustChangePassword) {
}
