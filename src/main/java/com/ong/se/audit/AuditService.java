package com.ong.se.audit;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.domain.AuditEvent;
import com.ong.se.audit.infrastructure.AuditEventRepository;
import com.ong.se.common.web.RequestContext;
import com.ong.se.identity.api.dto.AuditEventFilter;
import com.ong.se.identity.api.dto.AuditEventView;

import jakarta.persistence.criteria.Predicate;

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

	/**
	 * Consultation du journal d'audit (E7, D-04) : filtres optionnels
	 * (acteur, action, type d'entité, outcome, plage d'horodatage) sur une page
	 * donnée. Pagination via {@link Pageable} — la page commence à 0.
	 */
	@Transactional(readOnly = true)
	public Page<AuditEventView> search(AuditEventFilter filter, Pageable pageable) {
		Specification<AuditEvent> specification = (root, query, criteriaBuilder) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (filter.actorId() != null) {
				predicates.add(criteriaBuilder.equal(root.get("actorId"), filter.actorId()));
			}
			if (filter.action() != null) {
				predicates.add(criteriaBuilder.equal(root.get("action"), filter.action()));
			}
			if (filter.entityType() != null) {
				predicates.add(criteriaBuilder.like(root.get("entityType"), "%" + filter.entityType() + "%"));
			}
			if (filter.outcome() != null) {
				predicates.add(criteriaBuilder.equal(root.get("outcome"), filter.outcome()));
			}
			if (filter.from() != null) {
				predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("occurredAt"), filter.from()));
			}
			if (filter.to() != null) {
				predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("occurredAt"), filter.to()));
			}
			return predicates.isEmpty() ? criteriaBuilder.conjunction()
					: criteriaBuilder.and(predicates.toArray(new Predicate[0]));
		};
		return repository.findAll(specification, pageable).map(AuditService::toView);
	}

	/**
	 * Consultation d'un événement par identifiant (E7, D-04) : absent → absence
	 * de résultat ; l'absence est traduite en 404 par le contrôleur.
	 */
	@Transactional(readOnly = true)
	public Optional<AuditEventView> findById(UUID eventId) {
		return repository.findById(eventId).map(AuditService::toView);
	}

	private static AuditEventView toView(AuditEvent event) {
		return AuditEventView.from(event);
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
