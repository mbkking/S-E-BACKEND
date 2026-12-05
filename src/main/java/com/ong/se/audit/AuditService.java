// Classe Java AuditService du backend S&E.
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
import com.ong.se.identity.infrastructure.persistence.UserRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class AuditService {

	public static final String ACTOR_SYSTEM = "SYSTEM";
	public static final String ACTOR_USER = "USER";
	public static final String ACTOR_ANONYMOUS = "ANONYMOUS";

	public static final String OUTCOME_SUCCESS = "SUCCESS";
	public static final String OUTCOME_FAILURE = "FAILURE";

	private final AuditEventRepository repository;
	private final UserRepository userRepository;
	private final Clock clock;

	public AuditService(AuditEventRepository repository, UserRepository userRepository, Clock clock) {
		this.repository = repository;
		this.userRepository = userRepository;
		this.clock = clock;
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void record(String actorType, UUID actorId, String action, String outcome, String reason,
			String entityType, String entityId, String ip, String userAgent) {
		record(actorType, actorId, action, outcome, reason, entityType, entityId, null, null, ip, userAgent);
	}

	@Transactional(propagation = Propagation.MANDATORY)
	public void record(String actorType, UUID actorId, String action, String outcome, String reason,
			String entityType, String entityId, String beforeData, String afterData, String ip, String userAgent) {
		insert(actorType, actorId, action, outcome, reason, entityType, entityId, beforeData, afterData, ip,
				userAgent);
	}

	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void recordIsolatedFailure(UUID actorId, String action, String reason, String entityType, String entityId,
			String ip, String userAgent) {
		insert(ACTOR_USER, actorId, action, OUTCOME_FAILURE, reason, entityType, entityId, null, null, ip, userAgent);
	}

	@Transactional(readOnly = true)
	public Page<AuditEventView> search(AuditEventFilter filter, Pageable pageable) {
		return search(filter, null, pageable);
	}

	/**
	 * Recherche paginée du journal d'audit. {@code organizationScope} non nul
	 * restreint les résultats à une organisation (rôle DIR) ; {@code null}
	 * conserve la portée globale technique (ADMIN).
	 */
	@Transactional(readOnly = true)
	public Page<AuditEventView> search(AuditEventFilter filter, UUID organizationScope, Pageable pageable) {
		Specification<AuditEvent> specification = (root, query, criteriaBuilder) -> {
			List<Predicate> predicates = new ArrayList<>();
			if (organizationScope != null) {
				predicates.add(criteriaBuilder.equal(root.get("organizationId"), organizationScope));
			}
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

	@Transactional(readOnly = true)
	public Optional<AuditEventView> findById(UUID eventId) {
		return findById(eventId, null);
	}

	@Transactional(readOnly = true)
	public Optional<AuditEventView> findById(UUID eventId, UUID organizationScope) {
		return repository.findById(eventId)
				.filter(event -> organizationScope == null || organizationScope.equals(event.getOrganizationId()))
				.map(AuditService::toView);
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
		event.setOrganizationId(resolveOrganization(actorId));
		event.setReason(reason);
		event.setEntityType(entityType);
		event.setEntityId(entityId);
		event.setBeforeData(beforeData);
		event.setAfterData(afterData);
		event.setIp(ip);
		event.setUserAgent(userAgent);
		repository.save(event);
	}

	private UUID resolveOrganization(UUID actorId) {
		if (actorId == null) {
			return null;
		}
		return userRepository.findById(actorId)
				.map(user -> user.getOrganization().getId())
				.orElse(null);
	}
}
