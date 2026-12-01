package com.ong.se.identity.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Requête de rafraîchissement (Catalogue p. 5 : {@code refreshToken}).
 * Rotation atomique : le jeton présenté ne sert qu'une fois.
 */
public record RefreshRequest(@NotBlank @Size(max = 512) String refreshToken) {
}
