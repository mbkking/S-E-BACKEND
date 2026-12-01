// Classe Java CreatedUserResponse du backend S&E.
package com.ong.se.identity.api.dto;

import java.util.UUID;

public record CreatedUserResponse(UUID id, String email, String temporaryPassword, boolean mustChangePassword) {
}
