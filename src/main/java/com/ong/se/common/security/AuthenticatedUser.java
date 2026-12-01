// Classe Java AuthenticatedUser du backend S&E.
package com.ong.se.common.security;

import java.util.UUID;

public record AuthenticatedUser(UUID userId, UUID sessionId, long authzVersion) {
}
