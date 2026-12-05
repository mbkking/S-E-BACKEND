// Service applicatif des bailleurs du module M1 Projets et programmes.
package com.ong.se.project.application;

import java.time.Instant;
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
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.project.api.dto.ArchiveDonorRequest;
import com.ong.se.project.api.dto.DonorRequest;
import com.ong.se.project.api.dto.DonorView;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.DonorType;
import com.ong.se.project.domain.ProjectStatus;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class DonorService {

	private static final String NOT_FOUND = "Ressource introuvable.";
	private static final String ENTITY_DONOR = "DONOR";

	private final DonorRepository donorRepository;
	private final ProjectRefRepository projectRepository;
	private final UserRepository userRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;

	public DonorService(DonorRepository donorRepository, ProjectRefRepository projectRepository,
			UserRepository userRepository, ScopeGuard scopeGuard, AuditService auditService) {
		this.donorRepository = donorRepository;
		this.projectRepository = projectRepository;
		this.userRepository = userRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public Page<DonorView> list(AuthenticatedUser actor, String q, String type, Boolean active, Pageable pageable) {
		User actorUser = requireActor(actor);
		UUID organizationId = actorUser.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);

		Specification<Donor> spec = (root, query, cb) -> {
			List<Predicate> parts = new ArrayList<>();
			parts.add(cb.equal(root.get("organization").get("id"), organizationId));
			if (q != null && !q.isBlank()) {
				String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
				parts.add(cb.or(cb.like(cb.lower(root.get("code")), pattern),
						cb.like(cb.lower(root.get("name")), pattern)));
			}
			if (type != null && !type.isBlank()) {
				parts.add(cb.equal(root.get("type"), parseType(type)));
			}
			if (active != null) {
				parts.add(cb.equal(root.get("active"), active));
			}
			return cb.and(parts.toArray(new Predicate[0]));
		};
		return donorRepository.findAll(spec, pageable).map(this::toView);
	}

	@Transactional(readOnly = true)
	public DonorView get(AuthenticatedUser actor, UUID donorId) {
		return toView(requireDonor(actor, donorId));
	}

	@Transactional
	public DonorView create(AuthenticatedUser actor, DonorRequest request, String ip, String userAgent) {
		User actorUser = requireActor(actor);
		UUID organizationId = actorUser.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);

		String code = requireNonBlank(request.code(), "code");
		String name = requireNonBlank(request.name(), "name");
		if (donorRepository.existsByOrganizationIdAndCodeIgnoreCase(organizationId, code)) {
			throw new ConflictException("Un bailleur existe déjà avec ce code dans l'organisation.");
		}

		Donor donor = new Donor(actorUser.getOrganization(), code, name);
		applyFields(donor, request);
		boolean active = request.active() == null || request.active();
		donor.setActive(active);
		if (!active) {
			donor.setArchivedAt(Instant.now());
		}
		donorRepository.save(donor);

		audit(actor.userId(), "DONOR_CREATED", null, "{\"code\":\"" + escape(code) + "\"}",
				donor.getId().toString(), ip, userAgent);
		return toView(donor);
	}

	@Transactional
	public DonorView update(AuthenticatedUser actor, UUID donorId, DonorRequest request, String ip, String userAgent) {
		Donor donor = requireDonor(actor, donorId);
		UUID organizationId = donor.getOrganization().getId();

		if (request.code() != null && !request.code().isBlank()) {
			String code = request.code().trim();
			donorRepository.findByOrganizationIdAndCode(organizationId, code)
					.filter(other -> !other.getId().equals(donor.getId()))
					.ifPresent(other -> {
						throw new ConflictException("Un bailleur existe déjà avec ce code dans l'organisation.");
					});
			donor.setCode(code);
		}
		if (request.name() != null && !request.name().isBlank()) {
			donor.setName(request.name().trim());
		}
		applyFields(donor, request);
		donorRepository.save(donor);

		audit(actor.userId(), "DONOR_UPDATED", null, null, donor.getId().toString(), ip, userAgent);
		return toView(donor);
	}

	@Transactional
	public DonorView archive(AuthenticatedUser actor, UUID donorId, ArchiveDonorRequest request, String ip, String userAgent) {
		Donor donor = requireDonor(actor, donorId);
		if (!donor.isActive()) {
			throw new ConflictException("Bailleur déjà archivé.");
		}
		long openProjects = projectRepository.countByDonor_IdAndStatusNot(donorId, ProjectStatus.CLOTURE);
		if (openProjects > 0) {
			throw new ConflictException("Bailleur référencé par des projets non clôturés : archivage impossible.");
		}
		donor.setActive(false);
		donor.setArchivedAt(Instant.now());
		donor.setArchiveReason(request == null ? null : trimToNull(request.reason()));
		donorRepository.save(donor);

		audit(actor.userId(), "DONOR_ARCHIVED", null, null, donor.getId().toString(), ip, userAgent);
		return toView(donor);
	}

	@Transactional
	public DonorView restore(AuthenticatedUser actor, UUID donorId, String ip, String userAgent) {
		Donor donor = requireDonor(actor, donorId);
		if (donor.isActive()) {
			throw new ConflictException("Bailleur déjà actif.");
		}
		donor.setActive(true);
		donor.setArchivedAt(null);
		donor.setArchiveReason(null);
		donorRepository.save(donor);

		audit(actor.userId(), "DONOR_RESTORED", null, null, donor.getId().toString(), ip, userAgent);
		return toView(donor);
	}

	private void applyFields(Donor donor, DonorRequest request) {
		if (request.type() != null) {
			donor.setType(request.type().isBlank() ? null : parseType(request.type()));
		}
		if (request.country() != null) donor.setCountry(trimToNull(request.country()));
		if (request.address() != null) donor.setAddress(trimToNull(request.address()));
		if (request.contactName() != null) donor.setContactName(trimToNull(request.contactName()));
		if (request.contactEmail() != null) donor.setContactEmail(trimToNull(request.contactEmail()));
		if (request.contactPhone() != null) donor.setContactPhone(trimToNull(request.contactPhone()));
		if (request.website() != null) donor.setWebsite(trimToNull(request.website()));
		if (request.institutionalInfo() != null) donor.setInstitutionalInfo(trimToNull(request.institutionalInfo()));
	}

	private Donor requireDonor(AuthenticatedUser actor, UUID donorId) {
		User actorUser = requireActor(actor);
		UUID organizationId = actorUser.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);
		return donorRepository.findByIdAndOrganizationId(donorId, organizationId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private DonorView toView(Donor d) {
		long projectCount = projectRepository.countByDonor_Id(d.getId());
		long activeProjectCount = projectRepository.countByDonor_IdAndStatusNot(d.getId(), ProjectStatus.CLOTURE);
		return new DonorView(d.getId(), d.getCode(), d.getName(),
				d.getType() == null ? null : d.getType().name(), d.getCountry(), d.getAddress(),
				d.getContactName(), d.getContactEmail(), d.getContactPhone(), d.getWebsite(),
				d.getInstitutionalInfo(), d.isActive(), d.getArchivedAt(), d.getArchiveReason(),
				projectCount, activeProjectCount, d.getCreatedAt(), d.getUpdatedAt(), d.getVersion());
	}

	private User requireActor(AuthenticatedUser actor) {
		if (actor == null || actor.userId() == null) {
			throw new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise.");
		}
		return userRepository.findById(actor.userId())
				.orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise."));
	}

	private void audit(UUID actorId, String action, String beforeData, String afterData, String entityId,
			String ip, String userAgent) {
		auditService.record(AuditService.ACTOR_USER, actorId, action, AuditService.OUTCOME_SUCCESS, null,
				ENTITY_DONOR, entityId, beforeData, afterData, ip, userAgent);
	}

	private static DonorType parseType(String value) {
		try {
			return DonorType.parse(value);
		}
		catch (IllegalArgumentException e) {
			throw new ValidationException("type", "type de bailleur invalide");
		}
	}

	private static String requireNonBlank(String value, String field) {
		if (value == null || value.isBlank()) throw new ValidationException(field, "ne peut pas être vide");
		return value.trim();
	}

	private static String trimToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private static String escape(String value) {
		return value == null ? "" : value.replace("\\", "\\\\").replace("\"", "\\\"");
	}
}
