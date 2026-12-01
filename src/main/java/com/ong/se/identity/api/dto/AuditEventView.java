// Classe Java AuditEventView du backend S&E.
package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.audit.domain.AuditEvent;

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
