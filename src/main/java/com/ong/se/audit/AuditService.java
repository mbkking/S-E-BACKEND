package com.ong.se.audit;

import java.time.Clock;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.common.web.RequestContext;

/**
 * Enregistre un événement d'audit append-only dans la transaction du appelant
 * (propagation {@code REQUIRED}) afin que l'écriture soit atomique avec le
 * changement d'état métier. Aucun secret n'est journalisé : {@code reason} ne
 * doit jamais contenir mot de passe, jeton ou empreinte.
 */
@Service
public class AuditService {

	public static final String ACTOR_SYSTEM = "SYSTEM";
	public static final String ACTOR_USER = "USER";
	public static final String ACTOR_ANONYMOUS = "ANONYMOUS";

	public static final String OUTCOME_SUCCESS = "SUCCESS";
	public static final String OUTCOME_FAILURE = "FAILURE";

	private final AuditEventRepository repository;
	private final Clock clock;

	public AuditService(AuditEventRepository repository, Clock clock) {
		this.repository = repository;
		this.clock = clock;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void record(String actorType, UUID actorId, String action, String outcome, String reason,
			String entityType, String entityId, String ip, String userAgent) {
		record(actorType, actorId, action, outcome, reason, entityType, entityId, null, null, ip, userAgent);
	}

	/**
	 * Variante avec données avant/après minimisées (D-02) : ne doit contenir que
	 * des identifiants techniques, des codes ou des noms de champs — jamais de
	 * PII superflue, mot de passe, jeton ou empreinte (N-07, D-05).
	 */
	@Transactional(propagation = Propagation.MANDATORY)
	public void record(String actorType, UUID actorId, String action, String outcome, String reason,
			String entityType, String entityId, String beforeData, String afterData, String ip, String userAgent) {
		insert(actorType, actorId, action, outcome, reason, entityType, entityId, beforeData, afterData, ip,
				userAgent);
	}

	/**
	 * Journalise un <strong>refus métier</strong> qui provoque le rollback de la
	 * transaction appelante (une exception levée juste après l'audit annulerait
	 * une écriture {@code MANDATORY}) : l'événement part dans une transaction
	 * dédiée et survit donc au rollback.
	 *
	 * <p>Réservé aux échecs sans effet de bord (B-10 : refus du retrait du
	 * dernier droit d'administration). Toute modification d'état doit rester
	 * atomique avec son audit via {@link #record}.</p>
	 */
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void recordIsolatedFailure(UUID actorId, String action, String reason, String entityType, String entityId,
			String ip, String userAgent) {
		insert(ACTOR_USER, actorId, action, OUTCOME_FAILURE, reason, entityType, entityId, null, null, ip, userAgent);
	}

	private void insert(String actorType, UUID actorId, String action, String outcome, String reason,
			String entityType, String entityId, String beforeData, String afterData, String ip, String userAgent) {
		AuditEvent event = new AuditEvent(actorType, action, outcome);
		event.setOccurredAt(clock.instant());
		event.setRequestId(RequestContext.requestId());
		event.setCorrelationId(RequestContext.correlationId());
		event.setActorId(actorId);
		event.setReason(reason);
		event.setEntityType(entityType);
		event.setEntityId(entityId);
		event.setBeforeData(beforeData);
		event.setAfterData(afterData);
		event.setIp(ip);
		event.setUserAgent(userAgent);
		repository.save(event);
	}
}
