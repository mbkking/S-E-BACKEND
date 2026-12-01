package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.audit.domain.AuditEvent;

/**
 * Consultation du journal d'audit (E7, D-04/D-05) : vue minimale exposée par
 * l'API, sans secret ni donnée personnelle superflue. {@code beforeData} /
 * {@code afterData} sont des JSON minimisés écrits au fil de l'audit (D-02) et
 * ne portent jamais de mot de passe, jeton ou empreinte (N-07, D-05).
 *
 * @param id            identifiant de l'événement
 * @param occurredAt    horodatage UTC de l'événement
 * @param action        action (ex. {@code AUTH_LOGIN_SUCCESS})
 * @param entityType    type d'entité concernée
 * @param entityId      identifiant de l'entité
 * @param outcome        {@code SUCCESS} ou {@code FAILURE}
 * @param reason         motif (ex. {@code INVALID_PASSWORD})
 * @param actorId        acteur (référence logique, sans FK bloquante)
 * @param actorType      {@code SYSTEM}, {@code USER} ou {@code ANONYMOUS}
 * @param requestId      identifiant de requête
 * @param correlationId identifiant de corrélation
 * @param errorCode      code d'erreur applicatif, si échec
 * @param beforeData     JSON avant (minimisé) ou {@code null}
 * @param afterData      JSON après (minimisé) ou {@code null}
 */
public record AuditEventView(UUID id, Instant occurredAt, String action, String entityType, String entityId,
		String outcome, String reason, UUID actorId, String actorType, String requestId, String correlationId,
		String errorCode, String beforeData, String afterData) {

	public static AuditEventView from(AuditEvent event) {
		return new AuditEventView(event.getId(), event.getOccurredAt(), event.getAction(), event.getEntityType(),
				event.getEntityId(), event.getOutcome(), event.getReason(), event.getActorId(), event.getActorType(),
				event.getRequestId(), event.getCorrelationId(), event.getErrorCode(), event.getBeforeData(),
				event.getAfterData());
	}
}
