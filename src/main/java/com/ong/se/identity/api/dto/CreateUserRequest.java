package com.ong.se.identity.api.dto;

import java.util.UUID;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Création de compte (E6, U-01, B-04) : aucun mot de passe dans la requête —
 * le serveur génère un mot de passe temporaire et impose le changement à la
 * première connexion. {@code organizationId} absent ⇒ organisation de
 * l'acteur (vérifiée contre son périmètre).
 *
 * @param email           adresse normalisée en minuscules (N-07)
 * @param firstName       prénom
 * @param lastName        nom
 * @param phone           téléphone facultatif
 * @param organizationId  organisation cible, facultative (défaut : celle de l'acteur)
 */
public record CreateUserRequest(
		@NotBlank @Email String email,
		@NotBlank @Size(max = 100) String firstName,
		@NotBlank @Size(max = 100) String lastName,
		@Size(max = 30) String phone,
		UUID organizationId) {
}
