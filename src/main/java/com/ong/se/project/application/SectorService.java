// Service applicatif du referentiel des secteurs d'intervention (B26).
package com.ong.se.project.application;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.api.dto.SectorRequest;
import com.ong.se.project.api.dto.SectorView;
import com.ong.se.project.domain.Sector;
import com.ong.se.project.infrastructure.SectorRepository;

import jakarta.persistence.criteria.Predicate;

/** Referentiel plat des secteurs, propre a l'organisation de l'appelant. */
@Service
public class SectorService {

	private static final String NOT_FOUND = "Ressource introuvable.";
	private static final String ENTITY_SECTOR = "SECTOR";

	private final SectorRepository sectorRepository;
	private final UserRepository userRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;

	public SectorService(SectorRepository sectorRepository, UserRepository userRepository, ScopeGuard scopeGuard,
			AuditService auditService) {
		this.sectorRepository = sectorRepository;
		this.userRepository = userRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public Page<SectorView> list(AuthenticatedUser actor, String q, Boolean active, Pageable pageable) {
		UUID organizationId = actorOrganization(actor);
		Specification<Sector> spec = (root, query, cb) -> {
			List<Predicate> parts = new ArrayList<>();
			parts.add(cb.equal(root.get("organization").get("id"), organizationId));
			if (q != null && !q.isBlank()) {
				String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
				parts.add(cb.or(cb.like(cb.lower(root.get("code")), pattern),
						cb.like(cb.lower(root.get("name")), pattern)));
			}
			if (active != null) {
				parts.add(cb.equal(root.get("active"), active));
			}
			return cb.and(parts.toArray(new Predicate[0]));
		};
		return sectorRepository.findAll(spec, pageable).map(this::toView);
	}

	@Transactional(readOnly = true)
	public SectorView get(AuthenticatedUser actor, UUID sectorId) {
		return toView(requireSector(actor, sectorId));
	}

	@Transactional
	public SectorView create(AuthenticatedUser actor, SectorRequest request, String ip, String userAgent) {
		User actorUser = requireActor(actor);
		UUID organizationId = actorUser.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);

		String code = requireNonBlank(request.code(), "code");
		String name = requireNonBlank(request.name(), "name");
		if (sectorRepository.existsByOrganizationIdAndCodeIgnoreCase(organizationId, code)) {
			throw new ConflictException("Un secteur existe deja avec ce code dans l'organisation.");
		}
		Sector sector = new Sector(actorUser.getOrganization(), code, name);
		sector.setDescription(trimToNull(request.description()));
		sector.setActive(request.active() == null || request.active());
		sectorRepository.save(sector);

		audit(actor.userId(), "SECTOR_CREATED", "{\"code\":\"" + escape(code) + "\"}", sector.getId().toString(),
				ip, userAgent);
		return toView(sector);
	}

	@Transactional
	public SectorView update(AuthenticatedUser actor, UUID sectorId, SectorRequest request, String ip,
			String userAgent) {
		Sector sector = requireSector(actor, sectorId);
		UUID organizationId = sector.getOrganization().getId();
		if (request.code() != null && !request.code().isBlank()) {
			String code = request.code().trim();
			sectorRepository.findByOrganizationIdAndCode(organizationId, code)
					.filter(other -> !other.getId().equals(sector.getId()))
					.ifPresent(other -> {
						throw new ConflictException("Un secteur existe deja avec ce code dans l'organisation.");
					});
			sector.setCode(code);
		}
		if (request.name() != null && !request.name().isBlank()) {
			sector.setName(request.name().trim());
		}
		if (request.description() != null) {
			sector.setDescription(trimToNull(request.description()));
		}
		if (request.active() != null) {
			sector.setActive(request.active());
		}
		sectorRepository.save(sector);

		audit(actor.userId(), "SECTOR_UPDATED", null, sector.getId().toString(), ip, userAgent);
		return toView(sector);
	}

	private Sector requireSector(AuthenticatedUser actor, UUID sectorId) {
		User actorUser = requireActor(actor);
		scopeGuard.requireOrganization(actor.userId(), actorUser.getOrganization().getId());
		Sector sector = sectorRepository.findById(sectorId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (!sector.getOrganization().getId().equals(actorUser.getOrganization().getId())) {
			throw new NotFoundException(NOT_FOUND);
		}
		return sector;
	}

	private UUID actorOrganization(AuthenticatedUser actor) {
		User actorUser = requireActor(actor);
		UUID organizationId = actorUser.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);
		return organizationId;
	}

	private User requireActor(AuthenticatedUser actor) {
		if (actor == null || actor.userId() == null) {
			throw new ValidationException("actor", "authentification requise");
		}
		return userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private SectorView toView(Sector sector) {
		return new SectorView(sector.getId(), sector.getCode(), sector.getName(), sector.getDescription(),
				sector.isActive(), sector.getCreatedAt(), sector.getUpdatedAt(), sector.getVersion());
	}

	private void audit(UUID actorId, String action, String afterData, String entityId, String ip, String userAgent) {
		auditService.record(AuditService.ACTOR_USER, actorId, action, AuditService.OUTCOME_SUCCESS, null, ENTITY_SECTOR,
				entityId, null, afterData, ip, userAgent);
	}

	private static String requireNonBlank(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new ValidationException(field, "valeur requise");
		}
		return value.trim();
	}

	private static String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private static String escape(String value) {
		return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
