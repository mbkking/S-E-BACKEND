// Classe Java AuditEventFilter du backend S&E.
package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

public record AuditEventFilter(UUID actorId, String action, String entityType, String outcome, Instant from, Instant to) {
}
