// DTO Java SessionView du backend S&E.
package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Vue d'une session active de l'utilisateur courant. Aucun secret (jeton de
 * rafraîchissement, hash) n'est exposé.
 */
public record SessionView(UUID id, String deviceId, String ip, String userAgent, Instant createdAt,
		Instant lastSeenAt, Instant expiresAt, boolean current) {
}
