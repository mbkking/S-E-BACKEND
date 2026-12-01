package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Demande de récupération de mot de passe (A-04) : un seul champ, la réponse
 * est toujours neutre quel que soit le résultat de la recherche.
 */
public record ForgotPasswordRequest(@NotBlank @Email @Size(max = 320) String email) {
}
