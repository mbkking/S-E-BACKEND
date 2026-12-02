// Service applicatif du module M1 Projets et programmes : CRUD projet, workflow statut, historique et audit.
package com.ong.se.project.application;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashSet;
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
import com.ong.se.common.web.SortWhitelist;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.api.dto.CloseProjectRequest;
import com.ong.se.project.api.dto.CreateProjectRequest;
import com.ong.se.project.api.dto.ProjectDetail;
import com.ong.se.project.api.dto.ProjectHistoryView;
import com.ong.se.project.api.dto.ProjectListItem;
import com.ong.se.project.api.dto.SuspendProjectRequest;
import com.ong.se.project.api.dto.UpdateProjectRequest;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.ProjectHistory;
import com.ong.se.project.domain.ProjectObjective;
import com.ong.se.project.domain.ProjectObjectiveType;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectStatus;
import com.ong.se.project.domain.ProjectZone;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.ProjectHistoryRepository;
import com.ong.se.project.infrastructure.ProjectObjectiveRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectZoneRepository;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;

@Service
public class ProjectService {

	public static final SortWhitelist SORT_WHITELIST = SortWhitelist.of("code", "name", "createdAt", "startDate", "endDate", "status")
			.withDefault("createdAt", org.springframework.data.domain.Sort.Direction.DESC);

	private static final String NOT_FOUND = "Ressource introuvable.";
	private static final String ENTITY_PROJECT = "PROJECT";

	private final ProjectRefRepository projectRepository;
	private final OrganizationRepository organizationRepository;
	private final DonorRepository donorRepository;
	private final UserRepository userRepository;
	private final UserRoleAssignmentRepository assignmentRepository;
	private final ProjectObjectiveRepository objectiveRepository;
	private final ProjectZoneRepository zoneRepository;
	private final ProjectHistoryRepository historyRepository;
	private final RegionRepository regionRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;

	public ProjectService(ProjectRefRepository projectRepository, OrganizationRepository organizationRepository,
			DonorRepository donorRepository, UserRepository userRepository,
			UserRoleAssignmentRepository assignmentRepository, ProjectObjectiveRepository objectiveRepository,
			ProjectZoneRepository zoneRepository, ProjectHistoryRepository historyRepository,
			RegionRepository regionRepository, ScopeGuard scopeGuard, AuditService auditService) {
		this.projectRepository = projectRepository;
		this.organizationRepository = organizationRepository;
		this.donorRepository = donorRepository;
		this.userRepository = userRepository;
		this.assignmentRepository = assignmentRepository;
		this.objectiveRepository = objectiveRepository;
		this.zoneRepository = zoneRepository;
		this.historyRepository = historyRepository;
		this.regionRepository = regionRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	@Transactional(readOnly = true)
	public Page<ProjectListItem> list(AuthenticatedUser actor, String q, String status, UUID donorId, UUID managerId,
			UUID regionId, LocalDate from, LocalDate to, Pageable pageable) {
		Set<UUID> orgIds = organizationIdsOf(actor.userId());
		if (orgIds.isEmpty()) {
			return Page.empty(pageable);
		}
		Specification<ProjectRef> spec = (root, query, cb) -> root.get("organization").get("id").in(orgIds);
		if (q != null && !q.isBlank()) {
			String pattern = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
			spec = spec.and((root, query, cb) -> cb.or(cb.like(cb.lower(root.get("code")), pattern),
					cb.like(cb.lower(root.get("name")), pattern)));
		}
		if (status != null && !status.isBlank()) {
			ProjectStatus st = parseStatus(status, "status");
			spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), st));
		}
		if (donorId != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("donor").get("id"), donorId));
		}
		if (managerId != null) {
			spec = spec.and((root, query, cb) -> cb.equal(root.get("manager").get("id"), managerId));
		}
		if (from != null) {
			spec = spec.and((root, query, cb) -> cb.greaterThanOrEqualTo(root.get("startDate"), from));
		}
		if (to != null) {
			spec = spec.and((root, query, cb) -> cb.lessThanOrEqualTo(root.get("endDate"), to));
		}
		if (regionId != null) {
			spec = spec.and((root, query, cb) -> {
				var sub = query.subquery(UUID.class);
				var z = sub.from(ProjectZone.class);
				sub.select(z.get("project").get("id")).where(cb.equal(z.get("region").get("id"), regionId));
				return root.get("id").in(sub);
			});
		}
		return projectRepository.findAll(spec, pageable).map(this::toListItem);
	}

	@Transactional
	public ProjectDetail create(AuthenticatedUser actor, CreateProjectRequest request, String ip, String userAgent) {
		User actorUser = requireActor(actor);
		Organization organization = actorUser.getOrganization();
		scopeGuard.requireOrganization(actor.userId(), organization.getId());

		String code = requireNonBlank(request.code(), "code");
		String name = requireNonBlank(request.name(), "name");
		if (projectRepository.findByOrganizationIdAndCode(organization.getId(), code).isPresent()) {
			throw new ConflictException("Un projet existe déjà avec ce code dans l'organisation.");
		}
		validateDates(request.startDate(), request.endDate());
		validateBudget(request.budget(), request.currency());
		validateTarget(request.directHouseholdsTarget());

		ProjectRef project = new ProjectRef(organization, code, name);
		project.setDescription(trimToNull(request.description()));
		project.setBudgetAmount(request.budget());
		project.setCurrency(trimToNull(request.currency()));
		project.setStartDate(request.startDate());
		project.setEndDate(request.endDate());
		project.setDirectHouseholdsTarget(request.directHouseholdsTarget());
		project.setStatus(ProjectStatus.EN_PREPARATION);
		if (request.donorId() != null) {
			project.setDonor(requireDonor(request.donorId(), organization.getId()));
		}
		if (request.managerId() != null) {
			project.setManager(requireUser(request.managerId()));
		}
		projectRepository.save(project);

		if (request.regionIds() != null) {
			for (UUID regionId : request.regionIds()) {
				Region region = regionRepository.findById(regionId)
						.orElseThrow(() -> new ValidationException("regionIds", "région introuvable: " + regionId));
				ProjectZone zone = new ProjectZone(project);
				zone.setRegion(region);
				zoneRepository.save(zone);
			}
		}
		if (request.objectives() != null) {
			int order = 0;
			for (CreateProjectRequest.ObjectiveInput in : request.objectives()) {
				ProjectObjectiveType type = parseObjectiveType(in.type());
				if (in.text() == null || in.text().isBlank()) {
					throw new ValidationException("objectives", "texte objectif requis");
				}
				ProjectObjective obj = new ProjectObjective(project, type, in.text().trim());
				obj.setSortOrder(order++);
				objectiveRepository.save(obj);
			}
		}

		recordHistory(project, "PROJECT_CREATED", null, ProjectStatus.EN_PREPARATION.name(), actorUser, null);
		audit(actor.userId(), "PROJECT_CREATED", null, "{\"code\":\"" + escape(code) + "\"}", project.getId().toString(), ip, userAgent);
		return toDetail(project);
	}

	@Transactional(readOnly = true)
	public ProjectDetail get(AuthenticatedUser actor, UUID projectId) {
		ProjectRef project = requireProject(actor, projectId);
		return toDetail(project);
	}

	@Transactional
	public ProjectDetail update(AuthenticatedUser actor, UUID projectId, UpdateProjectRequest request, String ifMatch,
			String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireMatchingVersion(project.getVersion(), ifMatch);
		if (!request.getUnknown().isEmpty()) {
			throw new ValidationException(request.getUnknown().iterator().next(), "champ inconnu");
		}
		Set<String> provided = request.getProvided();
		if (provided.isEmpty()) {
			throw new ValidationException("body", "au moins un champ à modifier est requis");
		}
		if (provided.contains("status")) {
			throw new ValidationException("status", "le statut se modifie via les commandes workflow");
		}
		if (project.getStatus() == ProjectStatus.CLOTURE) {
			throw new ConflictException("Projet clôturé : modification non autorisée.");
		}

		if (provided.contains("code")) {
			String code = requireNonBlank(request.getCode(), "code");
			projectRepository.findByOrganizationIdAndCode(project.getOrganization().getId(), code)
					.filter(other -> !other.getId().equals(project.getId()))
					.ifPresent(other -> { throw new ConflictException("Un projet existe déjà avec ce code dans l'organisation."); });
			project.setCode(code);
		}
		if (provided.contains("name")) project.setName(requireNonBlank(request.getName(), "name"));
		if (provided.contains("description")) project.setDescription(trimToNull(request.getDescription()));
		if (provided.contains("donorId")) project.setDonor(request.getDonorId() == null ? null : requireDonor(request.getDonorId(), project.getOrganization().getId()));
		if (provided.contains("budget")) { validateBudget(request.getBudget(), provided.contains("currency") ? request.getCurrency() : project.getCurrency()); project.setBudgetAmount(request.getBudget()); }
		if (provided.contains("currency")) { validateBudget(provided.contains("budget") ? request.getBudget() : project.getBudgetAmount(), request.getCurrency()); project.setCurrency(trimToNull(request.getCurrency())); }
		if (provided.contains("startDate")) project.setStartDate(request.getStartDate());
		if (provided.contains("endDate")) project.setEndDate(request.getEndDate());
		if (provided.contains("directHouseholdsTarget")) { validateTarget(request.getDirectHouseholdsTarget()); project.setDirectHouseholdsTarget(request.getDirectHouseholdsTarget()); }
		if (provided.contains("managerId")) project.setManager(request.getManagerId() == null ? null : requireUser(request.getManagerId()));
		validateDates(project.getStartDate(), project.getEndDate());

		projectRepository.save(project);
		User actorUser = requireActor(actor);
		recordHistory(project, "PROJECT_UPDATED", project.getStatus().name(), project.getStatus().name(), actorUser, null);
		audit(actor.userId(), "PROJECT_UPDATED", null, fieldsJson(provided), project.getId().toString(), ip, userAgent);
		return toDetail(project);
	}

	@Transactional(readOnly = true)
	public Page<ProjectHistoryView> history(AuthenticatedUser actor, UUID projectId, Pageable pageable) {
		requireProject(actor, projectId);
		return historyRepository.findByProjectId(projectId, pageable).map(this::toHistoryView);
	}

	@Transactional
	public ProjectDetail submit(AuthenticatedUser actor, UUID projectId, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireStatus(project, ProjectStatus.EN_PREPARATION, "soumettre");
		requireSubmissionReady(project);
		return transition(project, actor, ProjectStatus.SOUMIS, "PROJECT_SUBMITTED", null, ip, userAgent);
	}

	@Transactional
	public ProjectDetail approve(AuthenticatedUser actor, UUID projectId, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireStatus(project, ProjectStatus.SOUMIS, "approuver");
		project.setApprovedAt(Instant.now());
		return transition(project, actor, ProjectStatus.APPROUVE, "PROJECT_APPROVED", null, ip, userAgent);
	}

	@Transactional
	public ProjectDetail suspend(AuthenticatedUser actor, UUID projectId, SuspendProjectRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		if (project.getStatus() != ProjectStatus.APPROUVE && project.getStatus() != ProjectStatus.EN_COURS) {
			throw new ConflictException("Transition de statut non autorisée.");
		}
		String reason = request == null ? null : trimToNull(request.reason());
		if (reason == null) throw new ValidationException("reason", "motif requis");
		project.setSuspendedAt(Instant.now());
		project.setSuspensionReason(reason);
		return transition(project, actor, ProjectStatus.SUSPENDU, "PROJECT_SUSPENDED", reason, ip, userAgent);
	}

	@Transactional
	public ProjectDetail resume(AuthenticatedUser actor, UUID projectId, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireStatus(project, ProjectStatus.SUSPENDU, "reprendre");
		project.setSuspendedAt(null);
		project.setSuspensionReason(null);
		return transition(project, actor, ProjectStatus.EN_COURS, "PROJECT_RESUMED", null, ip, userAgent);
	}

	@Transactional
	public ProjectDetail close(AuthenticatedUser actor, UUID projectId, CloseProjectRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		if (project.getStatus() == ProjectStatus.CLOTURE) throw new ConflictException("Projet déjà clôturé.");
		if (project.getStatus() == ProjectStatus.EN_PREPARATION) throw new ConflictException("Un projet en préparation ne peut pas être clôturé directement.");
		project.setClosedAt(Instant.now());
		project.setClosureNote(request == null ? null : trimToNull(request.note()));
		project.setActive(false);
		return transition(project, actor, ProjectStatus.CLOTURE, "PROJECT_CLOSED", project.getClosureNote(), ip, userAgent);
	}

	private ProjectDetail transition(ProjectRef project, AuthenticatedUser actor, ProjectStatus target, String action, String comment, String ip, String userAgent) {
		ProjectStatus from = project.getStatus();
		project.setStatus(target);
		projectRepository.save(project);
		User actorUser = requireActor(actor);
		recordHistory(project, action, from.name(), target.name(), actorUser, comment);
		audit(actor.userId(), action, "{\"status\":\"" + from.name() + "\"}", "{\"status\":\"" + target.name() + "\"}", project.getId().toString(), ip, userAgent);
		return toDetail(project);
	}

	private void requireSubmissionReady(ProjectRef project) {
		if (project.getName() == null || project.getName().isBlank()) throw new ValidationException("name", "requis pour soumission");
		if (project.getBudgetAmount() == null) throw new ValidationException("budget", "requis pour soumission");
		if (project.getStartDate() == null) throw new ValidationException("startDate", "requis pour soumission");
		if (project.getEndDate() == null) throw new ValidationException("endDate", "requis pour soumission");
		if (project.getDonor() == null) throw new ValidationException("donorId", "requis pour soumission");
		if (objectiveRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(project.getId()).isEmpty())
			throw new ValidationException("objectives", "au moins un objectif requis pour soumission");
		validateDates(project.getStartDate(), project.getEndDate());
	}

	private void requireStatus(ProjectRef project, ProjectStatus expected, String action) {
		if (project.getStatus() != expected) {
			throw new ConflictException("Transition de statut non autorisée pour " + action + ".");
		}
	}

	private ProjectRef requireProject(AuthenticatedUser actor, UUID projectId) {
		scopeGuard.requireProject(actor.userId(), projectId);
		return projectRepository.findById(projectId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private User requireActor(AuthenticatedUser actor) {
		if (actor == null || actor.userId() == null) throw new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise.");
		return userRepository.findById(actor.userId()).orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise."));
	}

	private User requireUser(UUID userId) {
		return userRepository.findById(userId).orElseThrow(() -> new ValidationException("managerId", "utilisateur introuvable"));
	}

	private Donor requireDonor(UUID donorId, UUID organizationId) {
		Donor donor = donorRepository.findById(donorId).orElseThrow(() -> new ValidationException("donorId", "bailleur introuvable"));
		if (!donor.getOrganization().getId().equals(organizationId)) throw new ValidationException("donorId", "bailleur hors organisation");
		return donor;
	}

	private Set<UUID> organizationIdsOf(UUID userId) {
		Set<UUID> ids = new LinkedHashSet<>();
		for (UserRoleAssignment a : assignmentRepository.findByUserId(userId)) ids.add(a.getOrganization().getId());
		return ids;
	}

	private void recordHistory(ProjectRef project, String action, String from, String to, User actor, String comment) {
		ProjectHistory h = new ProjectHistory(project, action);
		h.setStatusFrom(from);
		h.setStatusTo(to);
		h.setActor(actor);
		h.setComment(comment);
		historyRepository.save(h);
	}

	private void audit(UUID actorId, String action, String beforeData, String afterData, String entityId, String ip, String userAgent) {
		auditService.record(AuditService.ACTOR_USER, actorId, action, AuditService.OUTCOME_SUCCESS, null, ENTITY_PROJECT, entityId, beforeData, afterData, ip, userAgent);
	}

	private ProjectListItem toListItem(ProjectRef p) {
		return new ProjectListItem(p.getId(), p.getCode(), p.getName(), p.getStatus().name(),
				p.getDonor() == null ? null : p.getDonor().getId(), p.getManager() == null ? null : p.getManager().getId(),
				p.getStartDate(), p.getEndDate());
	}

	private ProjectDetail toDetail(ProjectRef p) {
		List<ProjectDetail.ProjectObjectiveView> objectives = objectiveRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(p.getId()).stream()
				.map(o -> new ProjectDetail.ProjectObjectiveView(o.getId(), o.getType().name(), o.getText(), o.getSortOrder())).toList();
		return new ProjectDetail(p.getId(), p.getCode(), p.getName(), p.getDescription(), p.getStatus().name(),
				p.getOrganization().getId(), p.getDonor() == null ? null : p.getDonor().getId(), p.getBudgetAmount(), p.getCurrency(),
				p.getStartDate(), p.getEndDate(), p.getDirectHouseholdsTarget(), p.getManager() == null ? null : p.getManager().getId(),
				p.getSubmittedAt(), p.getApprovedAt(), p.getSuspendedAt(), p.getClosedAt(), p.getSuspensionReason(), p.getClosureNote(),
				p.getCreatedAt(), p.getUpdatedAt(), p.getVersion(), objectives);
	}

	private ProjectHistoryView toHistoryView(ProjectHistory h) {
		return new ProjectHistoryView(h.getId(), h.getAction(), h.getStatusFrom(), h.getStatusTo(),
				h.getActor() == null ? null : h.getActor().getId(), h.getComment(), h.getOccurredAt());
	}

	private static void validateDates(LocalDate start, LocalDate end) {
		if (start != null && end != null && end.isBefore(start)) {
			throw new ValidationException("endDate", "la date de fin doit être >= date de démarrage");
		}
	}

	private static void validateBudget(BigDecimal budget, String currency) {
		if (budget != null && budget.compareTo(BigDecimal.ZERO) < 0) throw new ValidationException("budget", "doit être >= 0");
		if (currency != null && currency.isBlank()) throw new ValidationException("currency", "ne peut pas être vide");
	}

	private static void validateTarget(Integer target) {
		if (target != null && target < 0) throw new ValidationException("directHouseholdsTarget", "doit être >= 0");
	}

	private static ProjectStatus parseStatus(String value, String field) {
		try { return ProjectStatus.valueOf(value.trim().toUpperCase(Locale.ROOT)); }
		catch (Exception e) { throw new ValidationException(field, "statut invalide"); }
	}

	private static ProjectObjectiveType parseObjectiveType(String value) {
		try { return ProjectObjectiveType.valueOf(value.trim().toUpperCase(Locale.ROOT)); }
		catch (Exception e) { throw new ValidationException("objectives.type", "type objectif invalide (GENERAL|SPECIFIC)"); }
	}

	private static void requireMatchingVersion(long current, String ifMatch) {
		if (ifMatch == null || ifMatch.isBlank()) return;
		String v = ifMatch.trim();
		if (v.length() >= 2 && v.startsWith("\"") && v.endsWith("\"")) v = v.substring(1, v.length() - 1);
		try { if (Long.parseLong(v) != current) throw new ConflictException("Version obsolète : la ressource a été modifiée entre-temps."); }
		catch (NumberFormatException e) { throw new ValidationException("If-Match", "version invalide"); }
	}

	private static String requireNonBlank(String value, String field) {
		if (value == null || value.isBlank()) throw new ValidationException(field, "ne peut pas être vide");
		return value.trim();
	}

	private static String trimToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }

	private static String fieldsJson(Set<String> fields) {
		return "{\"fields\":[" + fields.stream().sorted().map(f -> "\"" + f + "\"").reduce((a, b) -> a + "," + b).orElse("") + "]}";
	}

	private static String escape(String v) { return v == null ? "" : v.replace("\\", "\\\\").replace("\"", "\\\""); }
}
