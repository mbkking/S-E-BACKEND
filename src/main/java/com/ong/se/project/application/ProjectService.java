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
import com.ong.se.project.api.dto.ActivityAssignmentView;
import com.ong.se.project.api.dto.ActivityView;
import com.ong.se.project.api.dto.AssignActivityRequest;
import com.ong.se.project.api.dto.AssignProjectTeamRequest;
import com.ong.se.project.api.dto.CalendarItemView;
import com.ong.se.project.api.dto.CloseProjectRequest;
import com.ong.se.project.api.dto.ComponentView;
import com.ong.se.project.api.dto.CreateActivityRequest;
import com.ong.se.project.api.dto.CreateComponentRequest;
import com.ong.se.project.api.dto.CreateObjectiveRequest;
import com.ong.se.project.api.dto.CreateProjectRequest;
import com.ong.se.project.api.dto.CreateSubcomponentRequest;
import com.ong.se.project.api.dto.ObjectiveView;
import com.ong.se.project.api.dto.ProjectDetail;
import com.ong.se.project.api.dto.ProjectHistoryView;
import com.ong.se.project.api.dto.ProjectListItem;
import com.ong.se.project.api.dto.ProjectSummaryView;
import com.ong.se.project.api.dto.ProjectTeamView;
import com.ong.se.project.api.dto.ProjectZoneView;
import com.ong.se.project.api.dto.ReplaceCalendarRequest;
import com.ong.se.project.api.dto.ReplaceProjectZonesRequest;
import com.ong.se.project.api.dto.SubcomponentView;
import com.ong.se.project.api.dto.SuspendProjectRequest;
import com.ong.se.project.api.dto.UpdateActivityRequest;
import com.ong.se.project.api.dto.UpdateComponentRequest;
import com.ong.se.project.api.dto.UpdateObjectiveRequest;
import com.ong.se.project.api.dto.UpdateProjectRequest;
import com.ong.se.project.api.dto.UpdateSubcomponentRequest;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.ProjectHistory;
import com.ong.se.project.domain.ProjectObjective;
import com.ong.se.project.domain.ProjectObjectiveType;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectStatus;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectActivityAssignment;
import com.ong.se.project.domain.ProjectCalendarItem;
import com.ong.se.project.domain.ProjectComponent;
import com.ong.se.project.domain.ProjectSubcomponent;
import com.ong.se.project.domain.ProjectTeamAssignment;
import com.ong.se.project.domain.ProjectZone;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.ProjectActivityAssignmentRepository;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectCalendarItemRepository;
import com.ong.se.project.infrastructure.ProjectComponentRepository;
import com.ong.se.project.infrastructure.ProjectHistoryRepository;
import com.ong.se.project.infrastructure.ProjectObjectiveRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectSubcomponentRepository;
import com.ong.se.project.infrastructure.ProjectTeamAssignmentRepository;
import com.ong.se.project.infrastructure.ProjectZoneRepository;
import com.ong.se.project.domain.ActivityMilestone;
import com.ong.se.project.infrastructure.ActivityMilestoneRepository;
import com.ong.se.project.api.dto.ActivityLifecycleRequest;
import com.ong.se.project.api.dto.CompleteMilestoneRequest;
import com.ong.se.project.api.dto.MilestoneRequest;
import com.ong.se.project.api.dto.MilestoneView;
import com.ong.se.project.api.dto.ProjectProgressMethodRequest;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;
import com.ong.se.reference.infrastructure.persistence.CommuneRepository;
import com.ong.se.reference.infrastructure.persistence.DepartmentRepository;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;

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
	private final ProjectTeamAssignmentRepository teamAssignmentRepository;
	private final ProjectComponentRepository componentRepository;
	private final ProjectSubcomponentRepository subcomponentRepository;
	private final ProjectActivityRepository activityRepository;
	private final ProjectActivityAssignmentRepository activityAssignmentRepository;
	private final ProjectCalendarItemRepository calendarItemRepository;
	private final ProjectHistoryRepository historyRepository;
	private final ActivityMilestoneRepository milestoneRepository;
	private final RegionRepository regionRepository;
	private final DepartmentRepository departmentRepository;
	private final CommuneRepository communeRepository;
	private final VillageRepository villageRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;

	public ProjectService(ProjectRefRepository projectRepository, OrganizationRepository organizationRepository,
			DonorRepository donorRepository, UserRepository userRepository,
			UserRoleAssignmentRepository assignmentRepository, ProjectObjectiveRepository objectiveRepository,
			ProjectZoneRepository zoneRepository, ProjectTeamAssignmentRepository teamAssignmentRepository,
			ProjectComponentRepository componentRepository, ProjectSubcomponentRepository subcomponentRepository,
			ProjectActivityRepository activityRepository, ProjectActivityAssignmentRepository activityAssignmentRepository,
			ProjectCalendarItemRepository calendarItemRepository, ProjectHistoryRepository historyRepository,
			ActivityMilestoneRepository milestoneRepository,
			RegionRepository regionRepository, DepartmentRepository departmentRepository,
			CommuneRepository communeRepository, VillageRepository villageRepository, ScopeGuard scopeGuard, AuditService auditService) {
		this.projectRepository = projectRepository;
		this.organizationRepository = organizationRepository;
		this.donorRepository = donorRepository;
		this.userRepository = userRepository;
		this.assignmentRepository = assignmentRepository;
		this.objectiveRepository = objectiveRepository;
		this.zoneRepository = zoneRepository;
		this.teamAssignmentRepository = teamAssignmentRepository;
		this.componentRepository = componentRepository;
		this.subcomponentRepository = subcomponentRepository;
		this.activityRepository = activityRepository;
		this.activityAssignmentRepository = activityAssignmentRepository;
		this.calendarItemRepository = calendarItemRepository;
		this.historyRepository = historyRepository;
		this.milestoneRepository = milestoneRepository;
		this.regionRepository = regionRepository;
		this.departmentRepository = departmentRepository;
		this.communeRepository = communeRepository;
		this.villageRepository = villageRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	/**
	 * Metadonnees minimales de projet pour l'administration des affectations
	 * (arbitrage 1, B-09). Portee : organisation de l'appelant. Aucune donnee
	 * metier n'est exposee.
	 */
	@Transactional(readOnly = true)
	public List<com.ong.se.project.api.dto.ProjectMetadataView> listMetadata(AuthenticatedUser actor) {
		User actorUser = requireActor(actor);
		scopeGuard.requireOrganization(actor.userId(), actorUser.getOrganization().getId());
		return projectRepository.findByOrganizationId(actorUser.getOrganization().getId()).stream()
				.sorted(Comparator.comparing(ProjectRef::getCode, Comparator.nullsLast(String::compareToIgnoreCase)))
				.map(com.ong.se.project.api.dto.ProjectMetadataView::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public Page<ProjectListItem> list(AuthenticatedUser actor, String q, String status, UUID donorId, UUID managerId,
			UUID regionId, LocalDate from, LocalDate to, Pageable pageable) {
		// Perimetre projet : une affectation limitee a un projet ne doit pas exposer les autres projets de l organisation (aligne sur ScopeGuard.requireProject).
		Set<UUID> orgWide = new LinkedHashSet<>();
		Set<UUID> scopedProjects = new LinkedHashSet<>();
		for (UserRoleAssignment a : assignmentRepository.findByUserId(actor.userId())) {
			if (a.getProject() != null) scopedProjects.add(a.getProject().getId());
			else if (a.getOrganization() != null) orgWide.add(a.getOrganization().getId());
		}
		if (orgWide.isEmpty() && scopedProjects.isEmpty()) {
			return Page.empty(pageable);
		}
		Specification<ProjectRef> spec = (root, query, cb) -> {
			List<jakarta.persistence.criteria.Predicate> parts = new java.util.ArrayList<>();
			if (!orgWide.isEmpty()) parts.add(root.get("organization").get("id").in(orgWide));
			if (!scopedProjects.isEmpty()) parts.add(root.get("id").in(scopedProjects));
			return cb.or(parts.toArray(new jakarta.persistence.criteria.Predicate[0]));
		};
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
				p.getStartDate(), p.getEndDate(), p.getDirectHouseholdsTarget(), p.getProgressMethod(),
				p.getManager() == null ? null : p.getManager().getId(),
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

	@Transactional(readOnly = true)
	public List<ProjectZoneView> listZones(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return zoneRepository.findByProjectId(projectId).stream().map(this::toZoneView).toList();
	}

	@Transactional
	public List<ProjectZoneView> replaceZones(AuthenticatedUser actor, UUID projectId, ReplaceProjectZonesRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		if (project.getStatus() == ProjectStatus.CLOTURE) throw new ConflictException("Projet clôturé : modification non autorisée.");
		zoneRepository.deleteByProjectId(projectId);
		if (request != null && request.zones() != null) {
			for (ReplaceProjectZonesRequest.ZoneInput in : request.zones()) {
				ProjectZone zone = new ProjectZone(project);
				applyZoneInput(zone, in);
				zoneRepository.save(zone);
			}
		}
		User actorUser = requireActor(actor);
		recordHistory(project, "PROJECT_ZONES_REPLACED", project.getStatus().name(), project.getStatus().name(), actorUser, null);
		audit(actor.userId(), "PROJECT_ZONES_REPLACED", null, null, project.getId().toString(), ip, userAgent);
		return zoneRepository.findByProjectId(projectId).stream().map(this::toZoneView).toList();
	}

	@Transactional(readOnly = true)
	public List<ProjectTeamView> listTeam(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return teamAssignmentRepository.findByProjectId(projectId).stream().map(this::toTeamView).toList();
	}

	@Transactional
	public ProjectTeamView assignTeam(AuthenticatedUser actor, UUID projectId, AssignProjectTeamRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		if (project.getStatus() == ProjectStatus.CLOTURE) throw new ConflictException("Projet clôturé : modification non autorisée.");
		User user = userRepository.findById(request.userId()).orElseThrow(() -> new ValidationException("userId", "utilisateur introuvable"));
		ProjectTeamAssignment a = new ProjectTeamAssignment(project, user);
		a.setRoleLabel(trimToNull(request.roleLabel()));
		a.setStartDate(request.startDate());
		a.setEndDate(request.endDate());
		if (request.zoneId() != null) {
			ProjectZone zone = zoneRepository.findById(request.zoneId()).orElseThrow(() -> new ValidationException("zoneId", "zone introuvable"));
			if (!zone.getProject().getId().equals(project.getId())) throw new ValidationException("zoneId", "zone hors projet");
			a.setZone(zone);
		}
		validateDates(a.getStartDate(), a.getEndDate());
		teamAssignmentRepository.save(a);
		User actorUser = requireActor(actor);
		recordHistory(project, "PROJECT_TEAM_ASSIGNED", project.getStatus().name(), project.getStatus().name(), actorUser, null);
		audit(actor.userId(), "PROJECT_TEAM_ASSIGNED", null, "{\"userId\":\"" + user.getId() + "\"}", project.getId().toString(), ip, userAgent);
		return toTeamView(a);
	}

	@Transactional
	public void removeTeam(AuthenticatedUser actor, UUID projectId, UUID assignmentId, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		ProjectTeamAssignment a = teamAssignmentRepository.findByIdAndProjectId(assignmentId, projectId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		a.setActive(false);
		a.setEndDate(a.getEndDate() == null ? java.time.LocalDate.now() : a.getEndDate());
		teamAssignmentRepository.save(a);
		User actorUser = requireActor(actor);
		recordHistory(project, "PROJECT_TEAM_REMOVED", project.getStatus().name(), project.getStatus().name(), actorUser, null);
		audit(actor.userId(), "PROJECT_TEAM_REMOVED", null, "{\"assignmentId\":\"" + assignmentId + "\"}", project.getId().toString(), ip, userAgent);
	}

	private void applyZoneInput(ProjectZone zone, ReplaceProjectZonesRequest.ZoneInput in) {
		int count = (in.regionId() != null ? 1 : 0) + (in.departmentId() != null ? 1 : 0) + (in.communeId() != null ? 1 : 0) + (in.villageId() != null ? 1 : 0);
		if (count != 1) throw new ValidationException("zones", "exactement un niveau géographique doit être renseigné");
		if (in.regionId() != null) zone.setRegion(regionRepository.findById(in.regionId()).orElseThrow(() -> new ValidationException("regionId", "région introuvable")));
		if (in.departmentId() != null) zone.setDepartment(departmentRepository.findById(in.departmentId()).orElseThrow(() -> new ValidationException("departmentId", "département introuvable")));
		if (in.communeId() != null) zone.setCommune(communeRepository.findById(in.communeId()).orElseThrow(() -> new ValidationException("communeId", "commune introuvable")));
		if (in.villageId() != null) zone.setVillage(villageRepository.findById(in.villageId()).orElseThrow(() -> new ValidationException("villageId", "village introuvable")));
	}

	private ProjectZoneView toZoneView(ProjectZone z) {
		return new ProjectZoneView(z.getId(), z.getRegion() == null ? null : z.getRegion().getId(),
				z.getDepartment() == null ? null : z.getDepartment().getId(), z.getCommune() == null ? null : z.getCommune().getId(),
				z.getVillage() == null ? null : z.getVillage().getId());
	}

	private ProjectTeamView toTeamView(ProjectTeamAssignment a) {
		return new ProjectTeamView(a.getId(), a.getUser().getId(), a.getRoleLabel(), a.getZone() == null ? null : a.getZone().getId(),
				a.getStartDate(), a.getEndDate(), a.isActive());
	}


	@Transactional(readOnly = true)
	public List<ComponentView> listComponents(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return componentRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId).stream().map(this::toComponentView).toList();
	}

	@Transactional
	public ComponentView createComponent(AuthenticatedUser actor, UUID projectId, CreateComponentRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireNotClosed(project);
		ProjectComponent c = new ProjectComponent(project, requireNonBlank(request.name(), "name"));
		c.setCode(trimToNull(request.code())); c.setDescription(trimToNull(request.description())); c.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
		componentRepository.save(c);
		recordHistory(project, "PROJECT_COMPONENT_CREATED", project.getStatus().name(), project.getStatus().name(), requireActor(actor), null);
		audit(actor.userId(), "PROJECT_COMPONENT_CREATED", null, "{\"componentId\":\""+c.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toComponentView(c);
	}

	@Transactional
	public ComponentView updateComponent(AuthenticatedUser actor, UUID componentId, UpdateComponentRequest request, String ip, String userAgent) {
		ProjectComponent c = componentRepository.findById(componentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, c.getProject().getId());
		requireNotClosed(project);
		if (request.name() != null) c.setName(requireNonBlank(request.name(), "name"));
		if (request.code() != null) c.setCode(trimToNull(request.code()));
		if (request.description() != null) c.setDescription(trimToNull(request.description()));
		if (request.sortOrder() != null) c.setSortOrder(request.sortOrder());
		componentRepository.save(c);
		audit(actor.userId(), "PROJECT_COMPONENT_UPDATED", null, "{\"componentId\":\""+c.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toComponentView(c);
	}

	@Transactional
	public SubcomponentView createSubcomponent(AuthenticatedUser actor, UUID componentId, CreateSubcomponentRequest request, String ip, String userAgent) {
		ProjectComponent c = componentRepository.findById(componentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, c.getProject().getId());
		requireNotClosed(project);
		ProjectSubcomponent s = new ProjectSubcomponent(c, requireNonBlank(request.name(), "name"));
		s.setCode(trimToNull(request.code())); s.setDescription(trimToNull(request.description())); s.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
		subcomponentRepository.save(s);
		audit(actor.userId(), "PROJECT_SUBCOMPONENT_CREATED", null, "{\"subcomponentId\":\""+s.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toSubcomponentView(s);
	}

	@Transactional(readOnly = true)
	public List<SubcomponentView> listSubcomponents(AuthenticatedUser actor, UUID componentId) {
		ProjectComponent c = componentRepository.findById(componentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		requireProject(actor, c.getProject().getId());
		return subcomponentRepository.findByComponentIdOrderBySortOrderAscCreatedAtAsc(componentId).stream().map(this::toSubcomponentView).toList();
	}

	@Transactional
	public SubcomponentView updateSubcomponent(AuthenticatedUser actor, UUID subcomponentId, UpdateSubcomponentRequest request, String ip, String userAgent) {
		ProjectSubcomponent s = subcomponentRepository.findById(subcomponentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, s.getComponent().getProject().getId());
		requireNotClosed(project);
		if (request.name() != null) s.setName(requireNonBlank(request.name(), "name"));
		if (request.code() != null) s.setCode(trimToNull(request.code()));
		if (request.description() != null) s.setDescription(trimToNull(request.description()));
		if (request.sortOrder() != null) s.setSortOrder(request.sortOrder());
		subcomponentRepository.save(s);
		audit(actor.userId(), "PROJECT_SUBCOMPONENT_UPDATED", null, "{\"subcomponentId\":\""+s.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toSubcomponentView(s);
	}

	@Transactional(readOnly = true)
	public Page<ActivityView> listActivities(AuthenticatedUser actor, UUID projectId, Pageable pageable) {
		requireProject(actor, projectId);
		return activityRepository.findByProjectId(projectId, pageable).map(this::toActivityView);
	}

	@Transactional
	public ActivityView createActivity(AuthenticatedUser actor, CreateActivityRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, request.projectId());
		requireNotClosed(project);
		ProjectSubcomponent sub = subcomponentRepository.findById(request.subcomponentId()).orElseThrow(() -> new ValidationException("subcomponentId", "sous-composante introuvable"));
		if (!sub.getComponent().getProject().getId().equals(project.getId())) throw new ValidationException("subcomponentId", "sous-composante hors projet");
		ProjectActivity a = new ProjectActivity(project, sub, requireNonBlank(request.name(), "name"));
		a.setCode(trimToNull(request.code())); a.setDescription(trimToNull(request.description()));
		if (request.status() != null && !request.status().isBlank()) a.setStatus(request.status().trim());
		a.setStartDate(request.startDate()); a.setEndDate(request.endDate());
		validateDates(a.getStartDate(), a.getEndDate());
		if (request.quantity() != null && request.quantity().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("quantity", "doit être >= 0");
		a.setQuantity(request.quantity()); a.setUnit(trimToNull(request.unit()));
		if (request.responsibleId() != null) a.setResponsible(requireUser(request.responsibleId()));
		if (request.weight() != null) { if (request.weight().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("weight","doit être >= 0"); a.setWeight(request.weight()); }
		activityRepository.save(a);
		audit(actor.userId(), "PROJECT_ACTIVITY_CREATED", null, "{\"activityId\":\""+a.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toActivityView(a);
	}

	@Transactional(readOnly = true)
	public ActivityView getActivity(AuthenticatedUser actor, UUID activityId) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		requireProject(actor, a.getProject().getId());
		return toActivityView(a);
	}

	@Transactional
	public ActivityView updateActivity(AuthenticatedUser actor, UUID activityId, UpdateActivityRequest request, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		requireNotClosed(project);
		if (request.name() != null) a.setName(requireNonBlank(request.name(), "name"));
		if (request.code() != null) a.setCode(trimToNull(request.code()));
		if (request.description() != null) a.setDescription(trimToNull(request.description()));
		if (request.status() != null && !request.status().isBlank()) a.setStatus(request.status().trim());
		if (request.startDate() != null) a.setStartDate(request.startDate());
		if (request.endDate() != null) a.setEndDate(request.endDate());
		validateDates(a.getStartDate(), a.getEndDate());
		if (request.quantity() != null) { if (request.quantity().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("quantity","doit être >= 0"); a.setQuantity(request.quantity()); }
		if (request.unit() != null) a.setUnit(trimToNull(request.unit()));
		if (request.responsibleId() != null) a.setResponsible(requireUser(request.responsibleId()));
		if (request.weight() != null) { if (request.weight().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("weight","doit être >= 0"); a.setWeight(request.weight()); }
		activityRepository.save(a);
		audit(actor.userId(), "PROJECT_ACTIVITY_UPDATED", null, "{\"activityId\":\""+a.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toActivityView(a);
	}

	@Transactional(readOnly = true)
	public List<ActivityAssignmentView> listActivityAssignments(AuthenticatedUser actor, UUID activityId) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		requireProject(actor, a.getProject().getId());
		return activityAssignmentRepository.findByActivityId(activityId).stream().map(this::toActivityAssignmentView).toList();
	}

	@Transactional
	public ActivityAssignmentView assignActivity(AuthenticatedUser actor, UUID activityId, AssignActivityRequest request, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		requireNotClosed(project);
		User user = userRepository.findById(request.userId()).orElseThrow(() -> new ValidationException("userId", "utilisateur introuvable"));
		ProjectActivityAssignment asg = new ProjectActivityAssignment(a, user);
		asg.setRoleLabel(trimToNull(request.roleLabel())); asg.setStartDate(request.startDate()); asg.setEndDate(request.endDate());
		if (request.zoneId() != null) {
			ProjectZone zone = zoneRepository.findById(request.zoneId()).orElseThrow(() -> new ValidationException("zoneId", "zone introuvable"));
			if (!zone.getProject().getId().equals(project.getId())) throw new ValidationException("zoneId", "zone hors projet");
			asg.setZone(zone);
		}
		validateDates(asg.getStartDate(), asg.getEndDate());
		activityAssignmentRepository.save(asg);
		audit(actor.userId(), "PROJECT_ACTIVITY_ASSIGNED", null, "{\"assignmentId\":\""+asg.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toActivityAssignmentView(asg);
	}

	@Transactional
	public void removeActivityAssignment(AuthenticatedUser actor, UUID activityId, UUID assignmentId, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		ProjectActivityAssignment asg = activityAssignmentRepository.findByIdAndActivityId(assignmentId, activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		asg.setActive(false); if (asg.getEndDate() == null) asg.setEndDate(java.time.LocalDate.now());
		activityAssignmentRepository.save(asg);
		audit(actor.userId(), "PROJECT_ACTIVITY_ASSIGNMENT_REMOVED", null, "{\"assignmentId\":\""+assignmentId+"\"}", project.getId().toString(), ip, userAgent);
	}

	@Transactional(readOnly = true)
	public List<CalendarItemView> getCalendar(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return calendarItemRepository.findByProjectIdOrderBySortOrderAscStartDateAsc(projectId).stream().map(this::toCalendarView).toList();
	}

	@Transactional
	public List<CalendarItemView> replaceCalendar(AuthenticatedUser actor, UUID projectId, ReplaceCalendarRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireNotClosed(project);
		calendarItemRepository.deleteByProjectId(projectId);
		if (request != null && request.items() != null) {
			int i = 0;
			for (ReplaceCalendarRequest.ItemInput in : request.items()) {
				ProjectCalendarItem item = new ProjectCalendarItem(project, requireNonBlank(in.label(), "label"));
				item.setDescription(trimToNull(in.description())); item.setStartDate(in.startDate()); item.setEndDate(in.endDate());
				validateDates(item.getStartDate(), item.getEndDate());
				item.setMilestone(Boolean.TRUE.equals(in.milestone())); item.setSortOrder(in.sortOrder() == null ? i : in.sortOrder());
				calendarItemRepository.save(item); i++;
			}
		}
		audit(actor.userId(), "PROJECT_CALENDAR_REPLACED", null, null, project.getId().toString(), ip, userAgent);
		return getCalendar(actor, projectId);
	}

	@Transactional(readOnly = true)
	public List<ObjectiveView> listObjectives(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return objectiveRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId).stream().map(this::toObjectiveView).toList();
	}

	@Transactional
	public ObjectiveView createObjective(AuthenticatedUser actor, UUID projectId, CreateObjectiveRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireNotClosed(project);
		ProjectObjective o = new ProjectObjective(project, parseObjectiveType(request.type()), requireNonBlank(request.text(), "text"));
		o.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
		objectiveRepository.save(o);
		audit(actor.userId(), "PROJECT_OBJECTIVE_CREATED", null, "{\"objectiveId\":\""+o.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toObjectiveView(o);
	}

	@Transactional
	public ObjectiveView updateObjective(AuthenticatedUser actor, UUID objectiveId, UpdateObjectiveRequest request, String ip, String userAgent) {
		ProjectObjective o = objectiveRepository.findById(objectiveId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, o.getProject().getId());
		requireNotClosed(project);
		if (request.type() != null && !request.type().isBlank()) o.setType(parseObjectiveType(request.type()));
		if (request.text() != null) o.setText(requireNonBlank(request.text(), "text"));
		if (request.sortOrder() != null) o.setSortOrder(request.sortOrder());
		objectiveRepository.save(o);
		audit(actor.userId(), "PROJECT_OBJECTIVE_UPDATED", null, "{\"objectiveId\":\""+o.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toObjectiveView(o);
	}

	@Transactional(readOnly = true)
	public ProjectSummaryView summary(AuthenticatedUser actor, UUID projectId) {
		ProjectRef p = requireProject(actor, projectId);
		long components = componentRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId).size();
		long activities = activityRepository.findByProjectId(projectId).size();
		long team = teamAssignmentRepository.findByProjectId(projectId).stream().filter(ProjectTeamAssignment::isActive).count();
		return new ProjectSummaryView(p.getId(), p.getCode(), p.getName(), p.getStatus().name(), components, activities, team, java.util.Map.of());
	}

	private void requireNotClosed(ProjectRef project) {
		if (project.getStatus() == ProjectStatus.CLOTURE) throw new ConflictException("Projet clôturé : modification non autorisée.");
	}

	private ComponentView toComponentView(ProjectComponent c) { return new ComponentView(c.getId(), c.getProject().getId(), c.getCode(), c.getName(), c.getDescription(), c.getSortOrder()); }
	private SubcomponentView toSubcomponentView(ProjectSubcomponent s) { return new SubcomponentView(s.getId(), s.getComponent().getId(), s.getCode(), s.getName(), s.getDescription(), s.getSortOrder()); }

	@Transactional
	public ActivityView completeActivity(AuthenticatedUser actor, UUID activityId, ActivityLifecycleRequest request, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		requireNotClosed(project);
		a.setStatus("TERMINEE");
		a.setCompletedAt(Instant.now());
		a.setCancelledReason(null);
		activityRepository.save(a);
		audit(actor.userId(), "PROJECT_ACTIVITY_COMPLETED", null, "{\"activityId\":\""+a.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toActivityView(a);
	}

	@Transactional
	public ActivityView cancelActivity(AuthenticatedUser actor, UUID activityId, ActivityLifecycleRequest request, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		requireNotClosed(project);
		a.setStatus("ANNULEE");
		a.setCancelledReason(request == null ? null : trimToNull(request.reason()));
		activityRepository.save(a);
		audit(actor.userId(), "PROJECT_ACTIVITY_CANCELLED", null, "{\"activityId\":\""+a.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toActivityView(a);
	}

	@Transactional
	public ProjectDetail updateProjectProgressMethod(AuthenticatedUser actor, UUID projectId, ProjectProgressMethodRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireNotClosed(project);
		String method = requireNonBlank(request.progressMethod(), "progressMethod").toUpperCase(Locale.ROOT);
		if (!method.equals("QUANTITY_RATIO") && !method.equals("MILESTONES")) {
			throw new ValidationException("progressMethod", "valeur invalide");
		}
		project.setProgressMethod(method);
		projectRepository.save(project);
		audit(actor.userId(), "PROJECT_PROGRESS_METHOD_UPDATED", null, "{\"progressMethod\":\""+method+"\"}", project.getId().toString(), ip, userAgent);
		return toDetail(project);
	}

	@Transactional(readOnly = true)
	public List<MilestoneView> listMilestones(AuthenticatedUser actor, UUID activityId) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		requireProject(actor, a.getProject().getId());
		return milestoneRepository.findByActivityIdAndActiveTrueOrderByPlannedDateAscCreatedAtAsc(activityId).stream().map(this::toMilestoneView).toList();
	}

	@Transactional
	public MilestoneView createMilestone(AuthenticatedUser actor, UUID activityId, MilestoneRequest request, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		requireNotClosed(project);
		ActivityMilestone m = new ActivityMilestone(a, requireNonBlank(request.title(), "title"));
		m.setPlannedDate(request.plannedDate());
		if (request.weight() != null && request.weight().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("weight","doit être >= 0");
		m.setWeight(request.weight());
		m.setDeliverable(trimToNull(request.deliverable()));
		m.setEvidenceDocumentIds(toJsonIds(request.evidenceDocumentIds()));
		milestoneRepository.save(m);
		audit(actor.userId(), "PROJECT_ACTIVITY_MILESTONE_CREATED", null, "{\"milestoneId\":\""+m.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toMilestoneView(m);
	}

	@Transactional
	public MilestoneView updateMilestone(AuthenticatedUser actor, UUID activityId, UUID milestoneId, MilestoneRequest request, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		requireNotClosed(project);
		ActivityMilestone m = milestoneRepository.findByIdAndActivityId(milestoneId, activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (request.title() != null && !request.title().isBlank()) m.setTitle(request.title().trim());
		m.setPlannedDate(request.plannedDate());
		if (request.weight() != null) { if (request.weight().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("weight","doit être >= 0"); m.setWeight(request.weight()); }
		if (request.deliverable() != null) m.setDeliverable(trimToNull(request.deliverable()));
		if (request.evidenceDocumentIds() != null) m.setEvidenceDocumentIds(toJsonIds(request.evidenceDocumentIds()));
		milestoneRepository.save(m);
		audit(actor.userId(), "PROJECT_ACTIVITY_MILESTONE_UPDATED", null, "{\"milestoneId\":\""+m.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toMilestoneView(m);
	}

	@Transactional
	public MilestoneView completeMilestone(AuthenticatedUser actor, UUID activityId, UUID milestoneId, CompleteMilestoneRequest request, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		requireNotClosed(project);
		ActivityMilestone m = milestoneRepository.findByIdAndActivityId(milestoneId, activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		m.setCompletedAt(Instant.now());
		m.setCompletedComment(request == null ? null : trimToNull(request.comment()));
		if (request != null && request.evidenceDocumentIds() != null) m.setEvidenceDocumentIds(toJsonIds(request.evidenceDocumentIds()));
		milestoneRepository.save(m);
		audit(actor.userId(), "PROJECT_ACTIVITY_MILESTONE_COMPLETED", null, "{\"milestoneId\":\""+m.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toMilestoneView(m);
	}

	@Transactional
	public void deleteMilestone(AuthenticatedUser actor, UUID activityId, UUID milestoneId, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		requireNotClosed(project);
		ActivityMilestone m = milestoneRepository.findByIdAndActivityId(milestoneId, activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		m.setActive(false);
		milestoneRepository.save(m);
		audit(actor.userId(), "PROJECT_ACTIVITY_MILESTONE_DELETED", null, "{\"milestoneId\":\""+m.getId()+"\"}", project.getId().toString(), ip, userAgent);
	}

	private MilestoneView toMilestoneView(ActivityMilestone m) {
		return new MilestoneView(m.getId(), m.getActivity().getId(), m.getTitle(), m.getPlannedDate(), m.getWeight(), m.getDeliverable(), m.getCompletedAt(), m.getCompletedComment(), parseJsonIds(m.getEvidenceDocumentIds()), m.isActive());
	}

	private static String toJsonIds(List<UUID> ids) {
		if (ids == null || ids.isEmpty()) return "[]";
		StringBuilder sb = new StringBuilder("[");
		for (int i = 0; i < ids.size(); i++) { if (i > 0) sb.append(','); sb.append('"').append(ids.get(i)).append('"'); }
		return sb.append(']').toString();
	}

	private static List<UUID> parseJsonIds(String json) {
		if (json == null || json.isBlank() || "[]".equals(json.trim())) return List.of();
		String cleaned = json.trim();
		if (cleaned.startsWith("[")) cleaned = cleaned.substring(1);
		if (cleaned.endsWith("]")) cleaned = cleaned.substring(0, cleaned.length() - 1);
		if (cleaned.isBlank()) return List.of();
		java.util.ArrayList<UUID> out = new java.util.ArrayList<>();
		for (String part : cleaned.split(",")) {
			String v = part.trim().replace("\"", "");
			if (!v.isBlank()) out.add(UUID.fromString(v));
		}
		return out;
	}
	private ActivityView toActivityView(ProjectActivity a) { return new ActivityView(a.getId(), a.getProject().getId(), a.getSubcomponent().getId(), a.getCode(), a.getName(), a.getDescription(), a.getStatus(), a.getStartDate(), a.getEndDate(), a.getQuantity(), a.getUnit(), a.getResponsible() == null ? null : a.getResponsible().getId(), a.getWeight(), a.getCompletedAt(), a.getCancelledReason()); }
	private ActivityAssignmentView toActivityAssignmentView(ProjectActivityAssignment a) { return new ActivityAssignmentView(a.getId(), a.getActivity().getId(), a.getUser().getId(), a.getRoleLabel(), a.getZone() == null ? null : a.getZone().getId(), a.getStartDate(), a.getEndDate(), a.isActive()); }
	private CalendarItemView toCalendarView(ProjectCalendarItem i) { return new CalendarItemView(i.getId(), i.getLabel(), i.getDescription(), i.getStartDate(), i.getEndDate(), i.isMilestone(), i.getSortOrder()); }
	private ObjectiveView toObjectiveView(ProjectObjective o) { return new ObjectiveView(o.getId(), o.getType().name(), o.getText(), o.getSortOrder()); }

}
