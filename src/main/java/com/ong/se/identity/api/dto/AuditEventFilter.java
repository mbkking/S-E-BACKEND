package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Critères de consultation du journal d'audit (E7, D-04) : filtres optionnels,
 * au plus un critère métier actif. La plage {@code from}/{@code to} porte sur
 * l'horodatage ({@code occurredAt}).
 *
 * @param actorId    identifiant de l'acteur (filtre, optionnel)
 * @param action     action de l'événement, comme {@code AUTH_LOGIN_SUCCESS} (filtre, optionnel)
 * @param entityType type d'entité concernée (filtre, optionnel)
 * @param outcome     {@code SUCCESS} ou {@code FAILURE} (filtre, optionnel)
 * @param from        début de plage d'horodatage inclusif (filtre, optionnel)
 * @param to          fin de plage d'horodatage inclusif (filtre, optionnel)
 */
public record AuditEventFilter(UUID actorId, String action, String entityType, String outcome, Instant from, Instant to) {
}
