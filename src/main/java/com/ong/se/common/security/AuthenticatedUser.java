package com.ong.se.common.security;

import java.util.UUID;

/**
 * Principal authentifié à partir d'un access token : identité utilisateur,
 * session et version d'autorisation. Les permissions ne sont pas portées par le
 * jeton (N-06).
 */
public record AuthenticatedUser(UUID userId, UUID sessionId, long authzVersion) {
}
