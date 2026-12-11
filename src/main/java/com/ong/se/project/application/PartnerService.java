// Service applicatif des partenaires et des liens projet-partenaire (M1).
//
// Les bailleurs financiers sont geres par DonorService. Partner couvre les
// partenaires de mise en oeuvre, institutionnels et les autres parties
// prenantes.
package com.ong.se.project.application;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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
import com.ong.se.project.api.dto.ArchivePartnerRequest;
import com.ong.se.project.api.dto.PartnerRequest;
import com.ong.se.project.api.dto.PartnerView;
import com.ong.se.project.api.dto.ProjectPartnerRequest;
import com.ong.se.project.api.dto.ProjectPartnerView;
import com.ong.se.project.api.dto.ReplaceProjectPartnersRequest;
import com.ong.se.project.domain.Partner;
import com.ong.se.project.domain.PartnerType;
import com.ong.se.project.domain.ProjectPartner;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectStatus;
import com.ong.se.project.infrastructure.PartnerRepository;
import com.ong.se.project.infrastructure.ProjectPartnerRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;

import jakarta.persistence.criteria.Predicate;

@Service
public class PartnerService {

	private static final String NOT_FOUND = "Ressource introuvable.";

	private final PartnerRepository partnerRepository;
	private final ProjectPartnerRepository projectPartnerRepository;
	private final ProjectRefRepository projectRepository;
	private final UserRepository userRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;

	public PartnerService(PartnerRepository partnerRepository, ProjectPartnerRepository projectPartnerRepository,
			ProjectRefRepository projectRepository, UserRepository userRepository, ScopeGuard scopeGuard,
			AuditService auditService) {
		this.partnerRepository = partnerRepository;
		this.projectPartnerRepository = projectPartnerRepository;
		this.projectRepository = projectRepository;
		this.userRepository = userRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public Page<PartnerView> list(AuthenticatedUser actor, String q, String type, Boolean active, Pageable pageable) {
		User actorUser = requireActor(actor);
		UUID organizationId = actorUser.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);

		Specification<Partner> spec = (root, query, cb) -> {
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
		return partnerRepository.findAll(spec, pageable).map(this::toView);
	}

	@Transactional(readOnly = true)
	public PartnerView get(AuthenticatedUser actor, UUID partnerId) {
		return toView(requirePartner(actor, partnerId));
	}

	@Transactional
	public PartnerView create(AuthenticatedUser actor, PartnerRequest request, String ip, String userAgent) {
		User actorUser = requireActor(actor);
		UUID organizationId = actorUser.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);

		String name = requireNonBlank(request.name(), "name");
		String code = trimToNull(request.code());
		if (code != null && partnerRepository.existsByOrganizationIdAndCodeIgnoreCase(organizationId, code)) {
			throw new ConflictException("Un partenaire existe déjà avec ce code dans l'organisation.");
		}
		Partner partner = new Partner(actorUser.getOrganization(), code, name,
				request.type() == null || request.type().isBlank() ? PartnerType.OTHER : parseType(request.type()));
		applyFields(partner, request);
		boolean active = request.active() == null || request.active();
		partner.setActive(active);
		if (!active) {
			partner.setArchivedAt(Instant.now());
		}
		partnerRepository.save(partner);

		audit(actor.userId(), "PARTNER_CREATED", null, "{\"name\":\"" + escape(name) + "\"}",
				partner.getId().toString(), ip, userAgent);
		return toView(partner);
	}

	@Transactional
	public PartnerView update(AuthenticatedUser actor, UUID partnerId, PartnerRequest request, String ip, String userAgent) {
		Partner partner = requirePartner(actor, partnerId);
		UUID organizationId = partner.getOrganization().getId();

		if (request.name() != null && !request.name().isBlank()) {
			partner.setName(request.name().trim());
		}
		if (request.code() != null && !request.code().isBlank()) {
			String code = request.code().trim();
			partnerRepository.findByOrganizationIdAndCode(organizationId, code)
					.filter(other -> !other.getId().equals(partner.getId()))
					.ifPresent(other -> {
						throw new ConflictException("Un partenaire existe déjà avec ce code dans l'organisation.");
					});
			partner.setCode(code);
		}
		if (request.type() != null && !request.type().isBlank()) {
			partner.setType(parseType(request.type()));
		}
		applyFields(partner, request);
		partnerRepository.save(partner);

		audit(actor.userId(), "PARTNER_UPDATED", null, null, partner.getId().toString(), ip, userAgent);
		return toView(partner);
	}

	@Transactional
	public PartnerView archive(AuthenticatedUser actor, UUID partnerId, ArchivePartnerRequest request,
			String ip, String userAgent) {
		Partner partner = requirePartner(actor, partnerId);
		if (!partner.isActive()) {
			throw new ConflictException("Partenaire déjà archivé.");
		}
		long openLinks = projectPartnerRepository.countActiveLinksOnOpenProjects(partnerId, ProjectStatus.CLOTURE);
		if (openLinks > 0) {
			throw new ConflictException("Partenaire lié à des projets non clôturés : archivage impossible.");
		}
		partner.setActive(false);
		partner.setArchivedAt(Instant.now());
		partner.setArchiveReason(request == null ? null : trimToNull(request.reason()));
		partnerRepository.save(partner);

		audit(actor.userId(), "PARTNER_ARCHIVED", null, null, partner.getId().toString(), ip, userAgent);
		return toView(partner);
	}

	@Transactional
	public PartnerView restore(AuthenticatedUser actor, UUID partnerId, String ip, String userAgent) {
		Partner partner = requirePartner(actor, partnerId);
		if (partner.isActive()) {
			throw new ConflictException("Partenaire déjà actif.");
		}
		partner.setActive(true);
		partner.setArchivedAt(null);
		partner.setArchiveReason(null);
		partnerRepository.save(partner);

		audit(actor.userId(), "PARTNER_RESTORED", null, null, partner.getId().toString(), ip, userAgent);
		return toView(partner);
	}

	@Transactional(readOnly = true)
	public List<ProjectPartnerView> listProjectPartners(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return projectPartnerRepository.findByProjectIdAndActiveTrue(projectId).stream().map(this::toView).toList();
	}

	@Transactional
	public List<ProjectPartnerView> replaceProjectPartners(AuthenticatedUser actor, UUID projectId,
			ReplaceProjectPartnersRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireProjectWritable(project);
		List<ProjectPartnerRequest> requested = request == null || request.partners() == null
				? List.of() : request.partners();

		// Valider tous les partenaires avant de modifier les liens existants.
		Set<UUID> ids = new java.util.LinkedHashSet<>();
		for (ProjectPartnerRequest item : requested) {
			Partner partner = requireLinkablePartner(project, item.partnerId());
			ids.add(partner.getId());
		}

		for (ProjectPartner pp : projectPartnerRepository.findByProjectIdAndActiveTrue(projectId)) {
			pp.setActive(false);
			projectPartnerRepository.save(pp);
		}
		for (ProjectPartnerRequest item : requested) {
			upsert(project, item);
		}
		// Identifiants entre guillemets : la trace est stockée en jsonb.
		String partnerIds = ids.stream()
				.map(id -> "\"" + id + "\"")
				.collect(java.util.stream.Collectors.joining(",", "[", "]"));
		audit(actor.userId(), "PROJECT_PARTNERS_REPLACED", null,
				"{\"partnerIds\":" + partnerIds + "}", projectId.toString(), ip, userAgent);
		return listProjectPartners(actor, projectId);
	}

	@Transactional
	public ProjectPartnerView addProjectPartner(AuthenticatedUser actor, UUID projectId,
			ProjectPartnerRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireProjectWritable(project);
		ProjectPartner link = upsert(project, request);
		audit(actor.userId(), "PROJECT_PARTNER_ADDED", null,
				"{\"partnerId\":\"" + link.getPartner().getId() + "\"}", projectId.toString(), ip, userAgent);
		return toView(link);
	}

	@Transactional
	public void removeProjectPartner(AuthenticatedUser actor, UUID projectId, UUID partnerId, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireProjectWritable(project);
		ProjectPartner pp = projectPartnerRepository.findByProjectIdAndPartnerId(projectId, partnerId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		pp.setActive(false);
		projectPartnerRepository.save(pp);
		audit(actor.userId(), "PROJECT_PARTNER_REMOVED", null,
				"{\"partnerId\":\"" + partnerId + "\"}", projectId.toString(), ip, userAgent);
	}

	private ProjectPartner upsert(ProjectRef project, ProjectPartnerRequest request) {
		Partner partner = requireLinkablePartner(project, request.partnerId());
		ProjectPartner pp = projectPartnerRepository
				.findByProjectIdAndPartnerId(project.getId(), partner.getId())
				.orElseGet(() -> new ProjectPartner(project, partner));
		pp.setRole(trimToNull(request.role()));
		pp.setStartDate(request.startDate());
		pp.setEndDate(request.endDate());
		pp.setActive(true);
		return projectPartnerRepository.save(pp);
	}

	private Partner requireLinkablePartner(ProjectRef project, UUID partnerId) {
		Partner partner = partnerRepository.findById(partnerId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (!partner.isActive()) {
			throw new ValidationException("partnerId", "partenaire archivé");
		}
		if (partner.getOrganization() != null
				&& !partner.getOrganization().getId().equals(project.getOrganization().getId())) {
			throw new ValidationException("partnerId", "partenaire hors organisation du projet");
		}
		return partner;
	}

	private void applyFields(Partner partner, PartnerRequest request) {
		if (request.contactName() != null) partner.setContactName(trimToNull(request.contactName()));
		if (request.contactEmail() != null) partner.setContactEmail(trimToNull(request.contactEmail()));
		if (request.contactPhone() != null) partner.setContactPhone(trimToNull(request.contactPhone()));
		if (request.address() != null) partner.setAddress(trimToNull(request.address()));
		if (request.country() != null) partner.setCountry(trimToNull(request.country()));
		if (request.website() != null) partner.setWebsite(trimToNull(request.website()));
		if (request.notes() != null) partner.setNotes(trimToNull(request.notes()));
		if (request.active() != null) partner.setActive(request.active());
	}

	private Partner requirePartner(AuthenticatedUser actor, UUID partnerId) {
		User actorUser = requireActor(actor);
		UUID organizationId = actorUser.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);
		return partnerRepository.findByIdAndOrganizationId(partnerId, organizationId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private ProjectRef requireProject(AuthenticatedUser actor, UUID projectId) {
		scopeGuard.requireProject(actor.userId(), projectId);
		return projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private void requireProjectWritable(ProjectRef project) {
		if (project.getStatus() == ProjectStatus.CLOTURE) {
			throw new ConflictException("Projet clôturé : modification non autorisée.");
		}
	}

	private User requireActor(AuthenticatedUser actor) {
		if (actor == null || actor.userId() == null) {
			throw new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise.");
		}
		return userRepository.findById(actor.userId())
				.orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise."));
	}

	private PartnerView toView(Partner p) {
		return new PartnerView(p.getId(),
				p.getOrganization() == null ? null : p.getOrganization().getId(),
				p.getCode(), p.getName(), p.getType() == null ? null : p.getType().name(),
				p.getContactName(), p.getContactEmail(), p.getContactPhone(), p.getAddress(), p.getCountry(),
				p.getWebsite(), p.getNotes(), p.isActive(), p.getArchivedAt(), p.getArchiveReason(),
				p.getCreatedAt(), p.getUpdatedAt(), p.getVersion());
	}

	private ProjectPartnerView toView(ProjectPartner pp) {
		return new ProjectPartnerView(pp.getId(), pp.getProject().getId(), pp.getPartner().getId(),
				pp.getPartner().getName(), pp.getRole(), pp.getStartDate(), pp.getEndDate(), pp.isActive());
	}

	private void audit(UUID actorId, String action, String beforeData, String afterData, String entityId,
			String ip, String userAgent) {
		auditService.record(AuditService.ACTOR_USER, actorId, action, AuditService.OUTCOME_SUCCESS, null,
				"PARTNER", entityId, beforeData, afterData, ip, userAgent);
	}

	private static PartnerType parseType(String value) {
		try {
			return PartnerType.parse(value);
		}
		catch (IllegalArgumentException e) {
			throw new ValidationException("type", "type de partenaire invalide");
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
