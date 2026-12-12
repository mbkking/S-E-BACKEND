// Service applicatif du module M1 Projets et programmes : CRUD projet, workflow statut, historique et audit.
package com.ong.se.project.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
import com.ong.se.common.security.PermissionEvaluator;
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
import com.ong.se.project.api.dto.AxisView;
import com.ong.se.project.api.dto.BudgetLineView;
import com.ong.se.project.api.dto.CalendarItemView;
import com.ong.se.project.api.dto.CloseProjectRequest;
import com.ong.se.project.api.dto.ComponentView;
import com.ong.se.project.api.dto.CreateActivityRequest;
import com.ong.se.project.api.dto.CreateAxisRequest;
import com.ong.se.project.api.dto.CreateComponentRequest;
import com.ong.se.project.api.dto.CreateObjectiveRequest;
import com.ong.se.project.api.dto.CreateProjectRequest;
import com.ong.se.project.api.dto.CreateSubcomponentRequest;
import com.ong.se.project.api.dto.ObjectiveView;
import com.ong.se.project.api.dto.ProjectDetail;
import com.ong.se.project.api.dto.ProjectFundingInput;
import com.ong.se.project.api.dto.ProjectFundingView;
import com.ong.se.project.api.dto.ProjectHistoryView;
import com.ong.se.project.api.dto.ProjectListItem;
import com.ong.se.project.api.dto.ProjectPartnerView;
import com.ong.se.project.api.dto.ProjectStructureNodeView;
import com.ong.se.project.api.dto.ProjectSummaryView;
import com.ong.se.project.api.dto.ProjectTeamView;
import com.ong.se.project.api.dto.ProjectZoneInput;
import com.ong.se.project.api.dto.ProjectZoneView;
import com.ong.se.project.api.dto.ReplaceCalendarRequest;
import com.ong.se.project.api.dto.ReplaceProjectZonesRequest;
import com.ong.se.project.api.dto.SubcomponentView;
import com.ong.se.project.api.dto.SuspendProjectRequest;
import com.ong.se.project.api.dto.UpdateActivityRequest;
import com.ong.se.project.api.dto.UpdateAxisRequest;
import com.ong.se.project.api.dto.UpdateComponentRequest;
import com.ong.se.project.api.dto.UpdateObjectiveRequest;
import com.ong.se.project.api.dto.UpdateProjectRequest;
import com.ong.se.project.api.dto.UpdateSubcomponentRequest;
import com.ong.se.project.domain.Donor;
import com.ong.se.project.domain.ProjectAxis;
import com.ong.se.project.domain.ProjectHistory;
import com.ong.se.project.domain.ProjectObjective;
import com.ong.se.project.domain.ProjectObjectiveType;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectStatus;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectActivityAssignment;
import com.ong.se.project.domain.ProjectCalendarItem;
import com.ong.se.project.domain.ProjectComponent;
import com.ong.se.project.domain.ProjectFunding;
import com.ong.se.project.domain.ProjectKind;
import com.ong.se.project.domain.ProjectSector;
import com.ong.se.project.domain.ProjectSubcomponent;
import com.ong.se.project.domain.ProjectTeamAssignment;
import com.ong.se.project.domain.ProjectZone;
import com.ong.se.project.domain.Sector;
import com.ong.se.project.infrastructure.DonorRepository;
import com.ong.se.project.infrastructure.BudgetLineRepository;
import com.ong.se.project.infrastructure.ProjectActivityAssignmentRepository;
import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectAxisRepository;
import com.ong.se.project.infrastructure.ProjectCalendarItemRepository;
import com.ong.se.project.infrastructure.ProjectComponentRepository;
import com.ong.se.project.infrastructure.ProjectFundingRepository;
import com.ong.se.project.infrastructure.ProjectHistoryRepository;
import com.ong.se.project.infrastructure.ProjectObjectiveRepository;
import com.ong.se.project.infrastructure.ProjectPartnerRepository;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectSectorRepository;
import com.ong.se.project.infrastructure.ProjectSubcomponentRepository;
import com.ong.se.project.infrastructure.ProjectTeamAssignmentRepository;
import com.ong.se.project.infrastructure.ProjectZoneRepository;
import com.ong.se.project.infrastructure.SectorRepository;
import com.ong.se.execution.application.ProgressTotals;
import com.ong.se.execution.domain.ActivityProgress;
import com.ong.se.execution.infrastructure.ActivityProgressRepository;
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

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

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
	private final ProjectAxisRepository axisRepository;
	private final ProjectActivityRepository activityRepository;
	private final ProjectActivityAssignmentRepository activityAssignmentRepository;
	private final ProjectCalendarItemRepository calendarItemRepository;
	private final ProjectHistoryRepository historyRepository;
	private final ActivityMilestoneRepository milestoneRepository;
	private final ActivityProgressRepository activityProgressRepository;
	private final ProjectPartnerRepository projectPartnerRepository;
	private final BudgetLineRepository budgetLineRepository;
	private final ProjectFundingRepository projectFundingRepository;
	private final ProjectSectorRepository projectSectorRepository;
	private final SectorRepository sectorRepository;
	private final RegionRepository regionRepository;
	private final DepartmentRepository departmentRepository;
	private final CommuneRepository communeRepository;
	private final VillageRepository villageRepository;
	private final ScopeGuard scopeGuard;
	private final PermissionEvaluator permissionEvaluator;
	private ProjectNotifications notifications;
	private ProjectPeriod period;

	private final AuditService auditService;

	private final com.ong.se.document.application.EvidenceGuard evidenceGuard;

	public ProjectService(ProjectRefRepository projectRepository, OrganizationRepository organizationRepository,
			DonorRepository donorRepository, UserRepository userRepository,
			UserRoleAssignmentRepository assignmentRepository, ProjectObjectiveRepository objectiveRepository,
			ProjectZoneRepository zoneRepository, ProjectTeamAssignmentRepository teamAssignmentRepository,
			ProjectComponentRepository componentRepository, ProjectSubcomponentRepository subcomponentRepository,
			ProjectAxisRepository axisRepository,
			ProjectActivityRepository activityRepository, ProjectActivityAssignmentRepository activityAssignmentRepository,
			ProjectCalendarItemRepository calendarItemRepository, ProjectHistoryRepository historyRepository,
			ActivityMilestoneRepository milestoneRepository,
			ActivityProgressRepository activityProgressRepository,
			ProjectPartnerRepository projectPartnerRepository,
			BudgetLineRepository budgetLineRepository,
			ProjectFundingRepository projectFundingRepository, ProjectSectorRepository projectSectorRepository,
			SectorRepository sectorRepository,
			RegionRepository regionRepository, DepartmentRepository departmentRepository,
			CommuneRepository communeRepository, VillageRepository villageRepository, ScopeGuard scopeGuard,
			PermissionEvaluator permissionEvaluator, AuditService auditService,
            com.ong.se.document.application.EvidenceGuard evidenceGuard) {
        this.evidenceGuard = evidenceGuard;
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
		this.axisRepository = axisRepository;
		this.activityRepository = activityRepository;
		this.activityAssignmentRepository = activityAssignmentRepository;
		this.calendarItemRepository = calendarItemRepository;
		this.historyRepository = historyRepository;
		this.milestoneRepository = milestoneRepository;
		this.activityProgressRepository = activityProgressRepository;
		this.projectPartnerRepository = projectPartnerRepository;
		this.budgetLineRepository = budgetLineRepository;
		this.projectFundingRepository = projectFundingRepository;
		this.projectSectorRepository = projectSectorRepository;
		this.sectorRepository = sectorRepository;
		this.regionRepository = regionRepository;
		this.departmentRepository = departmentRepository;
		this.communeRepository = communeRepository;
		this.villageRepository = villageRepository;
		this.scopeGuard = scopeGuard;
		this.permissionEvaluator = permissionEvaluator;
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
		return projectRepository.findByOrganizationIdAndDeletedAtIsNull(actorUser.getOrganization().getId()).stream()
				.sorted(Comparator.comparing(ProjectRef::getCode, Comparator.nullsLast(String::compareToIgnoreCase)))
				.map(com.ong.se.project.api.dto.ProjectMetadataView::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public Page<ProjectListItem> list(AuthenticatedUser actor, String q, String status, UUID donorId, UUID managerId,
			UUID regionId, UUID departmentId, UUID communeId, UUID villageId, LocalDate from, LocalDate to,
			Pageable pageable) {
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
			return cb.and(cb.or(parts.toArray(new jakarta.persistence.criteria.Predicate[0])),
					cb.isNull(root.get("deletedAt")));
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
		Specification<ProjectRef> zoneFilter = zoneFilter(regionId, departmentId, communeId, villageId);
		if (zoneFilter != null) {
			spec = spec.and(zoneFilter);
		}
		Page<ProjectRef> page = projectRepository.findAll(spec, pageable);
		List<UUID> projectIds = page.getContent().stream().map(ProjectRef::getId).toList();
		Map<UUID, List<UUID>> sectorsByProject = projectIds.isEmpty() ? Map.of()
				: projectSectorRepository.findByProject_IdInOrderByCreatedAtAsc(projectIds).stream()
						.collect(Collectors.groupingBy(link -> link.getProject().getId(),
								Collectors.mapping(link -> link.getSector().getId(), Collectors.toList())));
		return page.map(p -> toListItem(p, sectorsByProject.getOrDefault(p.getId(), List.of())));
	}

	/**
	 * Filtre les projets dont au moins une zone couvre le niveau demande. Un
	 * projet peut stocker seulement le niveau le plus profond : un filtre region
	 * doit donc remonter la chaine village -> commune -> departement -> region.
	 */
	private static Specification<ProjectRef> zoneFilter(UUID regionId, UUID departmentId, UUID communeId, UUID villageId) {
		if (regionId == null && departmentId == null && communeId == null && villageId == null) {
			return null;
		}
		return (root, query, cb) -> {
			Subquery<UUID> sub = query.subquery(UUID.class);
			Root<ProjectZone> z = sub.from(ProjectZone.class);
			Join<?, ?> region = z.join("region", JoinType.LEFT);
			Join<?, ?> dept = z.join("department", JoinType.LEFT);
			Join<?, ?> deptRegion = dept.join("region", JoinType.LEFT);
			Join<?, ?> commune = z.join("commune", JoinType.LEFT);
			Join<?, ?> communeDept = commune.join("department", JoinType.LEFT);
			Join<?, ?> communeRegion = communeDept.join("region", JoinType.LEFT);
			Join<?, ?> village = z.join("village", JoinType.LEFT);
			Join<?, ?> villageCommune = village.join("commune", JoinType.LEFT);
			Join<?, ?> villageDept = villageCommune.join("department", JoinType.LEFT);
			Join<?, ?> villageRegion = villageDept.join("region", JoinType.LEFT);

			List<Predicate> predicates = new ArrayList<>();
			if (regionId != null) {
				predicates.add(cb.or(
						cb.equal(region.get("id"), regionId),
						cb.equal(deptRegion.get("id"), regionId),
						cb.equal(communeRegion.get("id"), regionId),
						cb.equal(villageRegion.get("id"), regionId)));
			}
			if (departmentId != null) {
				predicates.add(cb.or(
						cb.equal(dept.get("id"), departmentId),
						cb.equal(communeDept.get("id"), departmentId),
						cb.equal(villageDept.get("id"), departmentId)));
			}
			if (communeId != null) {
				predicates.add(cb.or(
						cb.equal(commune.get("id"), communeId),
						cb.equal(villageCommune.get("id"), communeId)));
			}
			if (villageId != null) {
				predicates.add(cb.equal(village.get("id"), villageId));
			}
			sub.select(z.get("project").get("id")).where(cb.and(predicates.toArray(new Predicate[0])));
			return root.get("id").in(sub);
		};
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
		validateTarget(request.directHouseholdsTarget(), "directHouseholdsTarget");
		validateTarget(request.beneficiariesTarget(), "beneficiariesTarget");

		ProjectRef project = new ProjectRef(organization, code, name);
		project.setDescription(trimToNull(request.description()));
		project.setGeneralObjective(trimToNull(request.generalObjective()));
		project.setBudgetAmount(request.budget());
		project.setCurrency(normalizeCurrency(request.currency()));
		project.setStartDate(request.startDate());
		project.setEndDate(request.endDate());
		project.setDirectHouseholdsTarget(request.directHouseholdsTarget());
		project.setBeneficiariesTarget(request.beneficiariesTarget());
		project.setStatus(ProjectStatus.EN_PREPARATION);
		project.setCreatedBy(actorUser);
		project.setKind(parseKind(request.kind()));
		if (request.programId() != null) {
			if (project.getKind() == ProjectKind.PROGRAM) {
				throw new ValidationException("programId", "un programme ne peut pas dependre d'un autre programme");
			}
			project.setProgram(requireProgram(request.programId(), organization.getId(), null));
		}
		if (request.donorId() != null) {
			project.setDonor(requireDonor(request.donorId(), organization.getId()));
		}
		if (request.managerId() != null) {
			project.setManager(requireUserInOrganization(request.managerId(), organization.getId(), "managerId"));
		}
		projectRepository.save(project);

		replaceSectors(project, request.sectorIds());
		replaceFundings(project, request.fundings());

		List<ProjectZoneInput> zoneInputs = new ArrayList<>();
		if (request.zones() != null && !request.zones().isEmpty()) {
			zoneInputs.addAll(request.zones());
		}
		else if (request.regionIds() != null) {
			for (UUID regionId : request.regionIds()) {
				zoneInputs.add(new ProjectZoneInput(regionId, null, null, null));
			}
		}
		saveZones(project, zoneInputs);

		if (request.objectives() != null) {
			int order = 0;
			String derivedGeneralObjective = null;
			for (CreateProjectRequest.ObjectiveInput in : request.objectives()) {
				ProjectObjectiveType type = parseObjectiveType(in.type());
				if (in.text() == null || in.text().isBlank()) {
					throw new ValidationException("objectives", "texte objectif requis");
				}
				ProjectObjective obj = new ProjectObjective(project, type, in.text().trim());
				obj.setSortOrder(order++);
				objectiveRepository.save(obj);
				if (type == ProjectObjectiveType.GENERAL && derivedGeneralObjective == null) {
					derivedGeneralObjective = in.text().trim();
				}
			}
			if (project.getGeneralObjective() == null && derivedGeneralObjective != null) {
				project.setGeneralObjective(derivedGeneralObjective);
				projectRepository.save(project);
			}
		}
		syncGeneralObjective(project);

		recordHistory(project, "PROJECT_CREATED", null, ProjectStatus.EN_PREPARATION.name(), actorUser, null);
		audit(actor.userId(), "PROJECT_CREATED", null, "{\"code\":\"" + escape(code) + "\"}", project.getId().toString(), ip, userAgent);
		return toDetail(actor, project);
	}

	@Transactional(readOnly = true)
	public ProjectDetail get(AuthenticatedUser actor, UUID projectId, String expand) {
		ProjectRef project = requireProject(actor, projectId);
		return toDetail(actor, project, parseExpand(expand));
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
		if (project.getStatus() != ProjectStatus.EN_PREPARATION) {
			throw new ConflictException("La fiche projet n'est modifiable qu'en préparation.");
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
		if (provided.contains("generalObjective")) project.setGeneralObjective(trimToNull(request.getGeneralObjective()));
		if (provided.contains("donorId")) project.setDonor(request.getDonorId() == null ? null : requireDonor(request.getDonorId(), project.getOrganization().getId()));
		if (provided.contains("budget")) {
			validateBudget(request.getBudget(), provided.contains("currency") ? request.getCurrency() : project.getCurrency());
			project.setBudgetAmount(request.getBudget());
		}
		if (provided.contains("currency")) {
			validateBudget(provided.contains("budget") ? request.getBudget() : project.getBudgetAmount(), request.getCurrency());
			project.setCurrency(normalizeCurrency(request.getCurrency()));
		}
		if (provided.contains("budget") || provided.contains("currency")) {
			requireProjectBudgetCoversComponents(project);
		}
		if (provided.contains("startDate")) project.setStartDate(request.getStartDate());
		if (provided.contains("endDate")) project.setEndDate(request.getEndDate());
		if (provided.contains("directHouseholdsTarget")) {
			validateTarget(request.getDirectHouseholdsTarget(), "directHouseholdsTarget");
			project.setDirectHouseholdsTarget(request.getDirectHouseholdsTarget());
		}
		if (provided.contains("beneficiariesTarget")) {
			validateTarget(request.getBeneficiariesTarget(), "beneficiariesTarget");
			project.setBeneficiariesTarget(request.getBeneficiariesTarget());
		}
		if (provided.contains("managerId")) {
			project.setManager(request.getManagerId() == null ? null
					: requireUserInOrganization(request.getManagerId(), project.getOrganization().getId(), "managerId"));
		}
		if (provided.contains("kind")) {
			project.setKind(parseKind(request.getKind()));
			if (project.getKind() == ProjectKind.PROJECT
					&& projectRepository.existsByProgram_IdAndDeletedAtIsNull(project.getId())) {
				throw new ConflictException("Un programme rattache encore des projets : le type ne peut pas etre change.");
			}
		}
		if (provided.contains("programId")) {
			project.setProgram(request.getProgramId() == null ? null
					: requireProgram(request.getProgramId(), project.getOrganization().getId(), project.getId()));
		}
		if (provided.contains("kind") || provided.contains("programId")) {
			validateProgramLink(project);
		}
		if (provided.contains("sectorIds")) {
			replaceSectors(project, request.getSectorIds());
		}
		if (provided.contains("fundings")) {
			replaceFundings(project, request.getFundings());
		}
		validateDates(project.getStartDate(), project.getEndDate());
		if (provided.contains("startDate") || provided.contains("endDate")) {
			period.requireContainsExisting(project.getId(), project.getStartDate(), project.getEndDate());
		}
		syncGeneralObjective(project);

		projectRepository.save(project);
		User actorUser = requireActor(actor);
		recordHistory(project, "PROJECT_UPDATED", project.getStatus().name(), project.getStatus().name(), actorUser, null);
		audit(actor.userId(), "PROJECT_UPDATED", null, fieldsJson(provided), project.getId().toString(), ip, userAgent);
		return toDetail(actor, project);
	}

	@Transactional
	public void delete(AuthenticatedUser actor, UUID projectId, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		if (project.getStatus() != ProjectStatus.EN_PREPARATION || project.getSubmittedAt() != null) {
			throw new ConflictException("Seul un projet en preparation jamais soumis peut etre supprime.");
		}
		if (project.getKind() == ProjectKind.PROGRAM
				&& projectRepository.existsByProgram_IdAndDeletedAtIsNull(project.getId())) {
			throw new ConflictException("Impossible de supprimer un programme rattache a des projets.");
		}
		User actorUser = requireActor(actor);
		project.setDeletedAt(Instant.now());
		project.setDeletedBy(actorUser);
		projectRepository.save(project);
		recordHistory(project, "PROJECT_DELETED", project.getStatus().name(), project.getStatus().name(), actorUser,
				null);
		audit(actor.userId(), "PROJECT_DELETED", null, "{\"code\":\"" + escape(project.getCode()) + "\"}",
				project.getId().toString(), ip, userAgent);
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
		syncGeneralObjective(project);
		requireSubmissionReady(project);
		project.setSubmittedAt(Instant.now());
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
	public ProjectDetail start(AuthenticatedUser actor, UUID projectId, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireStatus(project, ProjectStatus.APPROUVE, "démarrer");
		project.setStartedAt(Instant.now());
		project.setActive(true);
		return transition(project, actor, ProjectStatus.EN_COURS, "PROJECT_STARTED", null, ip, userAgent);
	}

	@Transactional
	public ProjectDetail returnForCorrection(AuthenticatedUser actor, UUID projectId, SuspendProjectRequest request,
			String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireStatus(project, ProjectStatus.SOUMIS, "retourner pour correction");
		String reason = request == null ? null : trimToNull(request.reason());
		if (reason == null) {
			throw new ValidationException("reason", "motif requis");
		}
		return transition(project, actor, ProjectStatus.EN_PREPARATION, "PROJECT_RETURNED", reason, ip, userAgent);
	}

	@Transactional
	public ProjectDetail reject(AuthenticatedUser actor, UUID projectId, SuspendProjectRequest request,
			String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireStatus(project, ProjectStatus.SOUMIS, "rejeter");
		String reason = request == null ? null : trimToNull(request.reason());
		if (reason == null) {
			throw new ValidationException("reason", "motif requis");
		}
		return transition(project, actor, ProjectStatus.EN_PREPARATION, "PROJECT_REJECTED", reason, ip, userAgent);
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
		if (project.getStartedAt() == null) {
			project.setStartedAt(Instant.now());
		}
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
		notifications.afterTransition(project, actor.userId(), action, comment);
		return toDetail(actor, project);
	}

	/** Notifications du cycle de vie ; injectees par setter pour ne pas alourdir le constructeur. */
	@org.springframework.beans.factory.annotation.Autowired
	void setNotifications(ProjectNotifications notifications) {
		this.notifications = notifications;
	}

	/** Cohérence des dates avec la période du projet (voir {@link ProjectPeriod}). */
	@org.springframework.beans.factory.annotation.Autowired
	void setPeriod(ProjectPeriod period) {
		this.period = period;
	}

	private void requireSubmissionReady(ProjectRef project) {
		if (project.getName() == null || project.getName().isBlank()) throw new ValidationException("name", "requis pour soumission");
		if (project.getBudgetAmount() == null) throw new ValidationException("budget", "requis pour soumission");
		if (project.getCurrency() == null || project.getCurrency().isBlank()) throw new ValidationException("currency", "devise requise pour soumission");
		if (project.getStartDate() == null) throw new ValidationException("startDate", "requis pour soumission");
		if (project.getEndDate() == null) throw new ValidationException("endDate", "requis pour soumission");
		if (project.getDonor() == null) throw new ValidationException("donorId", "requis pour soumission");
		if (project.getGeneralObjective() == null || project.getGeneralObjective().isBlank())
			throw new ValidationException("generalObjective", "objectif général requis pour soumission");
		if (zoneRepository.findByProjectId(project.getId()).isEmpty())
			throw new ValidationException("zones", "au moins une zone d'intervention requise pour soumission");
		validateDates(project.getStartDate(), project.getEndDate());
	}

	private void requireStatus(ProjectRef project, ProjectStatus expected, String action) {
		if (project.getStatus() != expected) {
			throw new ConflictException("Transition de statut non autorisée pour " + action + ".");
		}
	}

	private ProjectRef requireProject(AuthenticatedUser actor, UUID projectId) {
		scopeGuard.requireProject(actor.userId(), projectId);
		return projectRepository.findByIdAndDeletedAtIsNull(projectId)
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private User requireActor(AuthenticatedUser actor) {
		if (actor == null || actor.userId() == null) throw new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise.");
		return userRepository.findById(actor.userId()).orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED, "Authentification requise."));
	}

	/**
	 * Un utilisateur affecte (responsable, equipe, responsable d'activite) doit
	 * appartenir a l'organisation du projet. Verifier sa seule existence
	 * permettrait de sortir du perimetre metier.
	 */
	private User requireUserInOrganization(UUID userId, UUID organizationId, String field) {
		User user = userRepository.findById(userId)
				.orElseThrow(() -> new ValidationException(field, "utilisateur introuvable"));
		if (user.getOrganization() == null || !user.getOrganization().getId().equals(organizationId)) {
			throw new ValidationException(field, "utilisateur hors organisation du projet");
		}
		return user;
	}

	private Donor requireDonor(UUID donorId, UUID organizationId) {
		Donor donor = donorRepository.findById(donorId).orElseThrow(() -> new ValidationException("donorId", "bailleur introuvable"));
		if (!donor.getOrganization().getId().equals(organizationId)) throw new ValidationException("donorId", "bailleur hors organisation");
		if (!donor.isActive()) throw new ValidationException("donorId", "bailleur archivé");
		return donor;
	}

	private static ProjectKind parseKind(String value) {
		if (value == null || value.isBlank()) {
			return ProjectKind.PROJECT;
		}
		try {
			return ProjectKind.valueOf(value.trim().toUpperCase(Locale.ROOT));
		}
		catch (IllegalArgumentException exception) {
			throw new ValidationException("kind", "valeur attendue PROJECT ou PROGRAM");
		}
	}

	private ProjectRef requireProgram(UUID programId, UUID organizationId, UUID selfId) {
		ProjectRef program = projectRepository.findByIdAndDeletedAtIsNull(programId)
				.orElseThrow(() -> new ValidationException("programId", "programme introuvable"));
		if (!program.getOrganization().getId().equals(organizationId)) {
			throw new ValidationException("programId", "programme hors organisation");
		}
		if (program.getKind() != ProjectKind.PROGRAM) {
			throw new ValidationException("programId", "le projet cible n'est pas un programme");
		}
		if (selfId != null && program.getId().equals(selfId)) {
			throw new ValidationException("programId", "un projet ne peut pas etre son propre programme");
		}
		return program;
	}

	private static void validateProgramLink(ProjectRef project) {
		if (project.getKind() == ProjectKind.PROGRAM && project.getProgram() != null) {
			throw new ValidationException("programId", "un programme ne peut pas dependre d'un autre programme");
		}
	}

	/** Remplace la liste des secteurs d'un projet en conservant les liens inchanges. */
	private void replaceSectors(ProjectRef project, List<UUID> sectorIds) {
		List<ProjectSector> existing = projectSectorRepository.findByProject_IdOrderByCreatedAtAsc(project.getId());
		LinkedHashSet<UUID> requested = new LinkedHashSet<>();
		if (sectorIds != null) {
			for (UUID sectorId : sectorIds) {
				if (sectorId != null) {
					requested.add(sectorId);
				}
			}
		}
		UUID organizationId = project.getOrganization().getId();
		Map<UUID, Sector> found = sectorRepository.findByOrganizationIdAndIdIn(organizationId, requested).stream()
				.collect(Collectors.toMap(Sector::getId, sector -> sector));
		if (found.size() != requested.size()) {
			throw new ValidationException("sectorIds", "secteur introuvable ou hors organisation");
		}
		for (UUID sectorId : requested) {
			if (!found.get(sectorId).isActive()) {
				throw new ValidationException("sectorIds", "secteur archive : " + found.get(sectorId).getCode());
			}
		}
		Set<UUID> existingIds = existing.stream().map(link -> link.getSector().getId())
				.collect(Collectors.toSet());
		for (ProjectSector link : existing) {
			if (!requested.contains(link.getSector().getId())) {
				projectSectorRepository.delete(link);
			}
		}
		for (UUID sectorId : requested) {
			if (!existingIds.contains(sectorId)) {
				projectSectorRepository.save(new ProjectSector(project, found.get(sectorId)));
			}
		}
	}

	/** Remplace les sources de financement du projet ; le bailleur principal reste intact. */
	private void replaceFundings(ProjectRef project, List<ProjectFundingInput> fundings) {
		projectFundingRepository.deleteAll(projectFundingRepository.findByProject_IdOrderByCreatedAtAscIdAsc(project.getId()));
		if (fundings == null) {
			return;
		}
		UUID organizationId = project.getOrganization().getId();
		for (ProjectFundingInput input : fundings) {
			if (input == null || input.donorId() == null) {
				throw new ValidationException("fundings", "bailleur requis pour chaque financement");
			}
			Donor donor = requireDonor(input.donorId(), organizationId);
			if (input.amount() != null && input.amount().signum() < 0) {
				throw new ValidationException("fundings", "le montant doit etre positif ou nul");
			}
			validateDates(input.startDate(), input.endDate());
			ProjectFunding funding = new ProjectFunding(project, donor);
			funding.setLabel(trimToNull(input.label()));
			funding.setAmount(input.amount());
			funding.setCurrency(normalizeCurrency(input.currency()));
			funding.setStartDate(input.startDate());
			funding.setEndDate(input.endDate());
			projectFundingRepository.save(funding);
		}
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
		return toListItem(p, List.of());
	}

	private ProjectListItem toListItem(ProjectRef p, List<UUID> sectorIds) {
		return new ProjectListItem(p.getId(), p.getCode(), p.getName(), p.getStatus().name(),
				p.getDonor() == null ? null : p.getDonor().getId(), p.getDonor() == null ? null : p.getDonor().getName(),
				p.getManager() == null ? null : p.getManager().getId(), p.getManager() == null ? null : displayName(p.getManager()),
				p.getStartDate(), p.getEndDate(), p.getBeneficiariesTarget(),
				(p.getKind() == null ? ProjectKind.PROJECT : p.getKind()).name(),
				p.getProgram() == null ? null : p.getProgram().getId(),
				sectorIds);
	}

	private ProjectDetail toDetail(AuthenticatedUser actor, ProjectRef p) {
		return toDetail(actor, p, Set.of());
	}

	private ProjectDetail toDetail(AuthenticatedUser actor, ProjectRef p, Set<String> expand) {
		List<ProjectDetail.ProjectObjectiveView> objectives = objectiveRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(p.getId()).stream()
				.map(o -> new ProjectDetail.ProjectObjectiveView(o.getId(), o.getType().name(), o.getText(), o.getSortOrder())).toList();
		List<ProjectZoneView> zones = expand.contains("zones")
				? zoneRepository.findByProjectId(p.getId()).stream().map(this::toZoneView).toList()
				: null;
		List<ProjectPartnerView> partners = expand.contains("partners")
				? projectPartnerRepository.findByProjectIdAndActiveTrue(p.getId()).stream()
						.map(pp -> new ProjectPartnerView(pp.getId(), p.getId(), pp.getPartner().getId(),
								pp.getPartner().getName(), pp.getRole(), pp.getStartDate(), pp.getEndDate(), pp.isActive()))
						.toList()
				: null;
		List<ProjectStructureNodeView> structure = expand.contains("structure") ? loadStructure(p.getId()) : null;
		List<ProjectTeamView> team = expand.contains("team")
				? teamAssignmentRepository.findByProjectId(p.getId()).stream().map(this::toTeamView).toList()
				: null;
		List<BudgetLineView> budgetLines = expand.contains("budgetLines")
				&& permissionEvaluator.hasPermission(actor.userId(), "budget:read")
				? budgetLineRepository.findByProjectIdOrderByCodeAsc(p.getId()).stream().map(this::toBudgetLineView).toList()
				: null;
		List<UUID> sectorIds = projectSectorRepository.findByProject_IdOrderByCreatedAtAsc(p.getId()).stream()
				.map(link -> link.getSector().getId()).toList();
		List<ProjectFundingView> fundings = projectFundingRepository.findByProject_IdOrderByCreatedAtAscIdAsc(p.getId())
				.stream().map(this::toFundingView).toList();
		return new ProjectDetail(p.getId(), p.getCode(), p.getName(), p.getDescription(), p.getStatus().name(),
				p.getOrganization().getId(), p.getOrganization().getName(),
				p.getDonor() == null ? null : p.getDonor().getId(), p.getDonor() == null ? null : p.getDonor().getName(),
				p.getBudgetAmount(), p.getCurrency(),
				p.getStartDate(), p.getEndDate(), p.getGeneralObjective(), objectives,
				p.getDirectHouseholdsTarget(), p.getBeneficiariesTarget(), p.getProgressMethod(),
				p.getManager() == null ? null : p.getManager().getId(), p.getManager() == null ? null : displayName(p.getManager()),
				p.getStartedAt(), p.getSubmittedAt(), p.getApprovedAt(), p.getSuspendedAt(), p.getClosedAt(),
				p.getSuspensionReason(), p.getClosureNote(),
				p.getCreatedAt(), p.getUpdatedAt(), p.getVersion(),
				zones, partners, structure, team, budgetLines,
				(p.getKind() == null ? ProjectKind.PROJECT : p.getKind()).name(),
				p.getProgram() == null ? null : p.getProgram().getId(), sectorIds, fundings);
	}

	private ProjectFundingView toFundingView(ProjectFunding funding) {
		return new ProjectFundingView(funding.getId(), funding.getDonor().getId(), funding.getDonor().getName(),
				funding.getLabel(), funding.getAmount(), funding.getCurrency(), funding.getStartDate(),
				funding.getEndDate());
	}

	private List<ProjectStructureNodeView> loadStructure(UUID projectId) {
		List<ProjectStructureNodeView> nodes = new ArrayList<>();
		for (ProjectAxis axis : axisRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId)) {
			nodes.add(new ProjectStructureNodeView(axis.getId(), "AXIS", null, axis.getCode(), axis.getName(),
					axis.getDescription(), axis.getSortOrder(), BigDecimal.ZERO));
		}
		for (ProjectComponent component : componentRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId)) {
			nodes.add(new ProjectStructureNodeView(component.getId(), "COMPONENT",
					component.getAxis() == null ? null : component.getAxis().getId(), component.getCode(),
					component.getName(), component.getDescription(), component.getSortOrder(), budgetOf(component)));
		}
		for (ProjectSubcomponent subcomponent : subcomponentRepository
				.findByComponentProjectIdOrderBySortOrderAscCreatedAtAsc(projectId)) {
			nodes.add(new ProjectStructureNodeView(subcomponent.getId(), "SUBCOMPONENT",
					subcomponent.getComponent().getId(), subcomponent.getCode(), subcomponent.getName(),
					subcomponent.getDescription(), subcomponent.getSortOrder(), budgetOf(subcomponent)));
		}
		return nodes;
	}

	private BudgetLineView toBudgetLineView(com.ong.se.project.domain.BudgetLine line) {
		return new BudgetLineView(line.getId(), line.getProject().getId(), line.getCode(), line.getLabel(),
				line.getPlannedAmount(), line.getCommittedAmount(), line.getActualAmount(), line.getCurrency(),
				line.getPeriodLabel(), line.getCreatedAt(), line.getUpdatedAt());
	}

	private static Set<String> parseExpand(String expand) {
		if (expand == null || expand.isBlank()) {
			return Set.of();
		}
		Set<String> allowed = Set.of("zones", "partners", "structure", "team", "budgetLines");
		Set<String> result = new LinkedHashSet<>();
		for (String raw : expand.split(",")) {
			String value = raw.trim();
			if (value.isEmpty()) {
				continue;
			}
			if (!allowed.contains(value)) {
				throw new ValidationException("expand",
						"valeur inconnue: " + value + " (zones|partners|structure|team|budgetLines)");
			}
			result.add(value);
		}
		return result;
	}

	/**
	 * Garde une seule source de verite entre le champ texte
	 * {@code generalObjective} et l'objectif de type GENERAL. Le texte porte
	 * par le projet prime ; s'il est absent, il est derive de l'objectif.
	 */
	private void syncGeneralObjective(ProjectRef project) {
		List<ProjectObjective> generals = objectiveRepository
				.findByProjectIdAndTypeOrderBySortOrderAsc(project.getId(), ProjectObjectiveType.GENERAL);
		String generalObjective = trimToNull(project.getGeneralObjective());
		if (generalObjective == null) {
			if (!generals.isEmpty()) {
				project.setGeneralObjective(trimToNull(generals.get(0).getText()));
				projectRepository.save(project);
			}
			return;
		}
		if (generals.isEmpty()) {
			int nextOrder = objectiveRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(project.getId()).stream()
					.mapToInt(ProjectObjective::getSortOrder).max().orElse(-1) + 1;
			ProjectObjective objective = new ProjectObjective(project, ProjectObjectiveType.GENERAL, generalObjective);
			objective.setSortOrder(nextOrder);
			objectiveRepository.save(objective);
			return;
		}
		ProjectObjective general = generals.get(0);
		if (!generalObjective.equals(trimToNull(general.getText()))) {
			general.setText(generalObjective);
			objectiveRepository.save(general);
		}
	}

	private static String displayName(User user) {
		if (user == null) {
			return null;
		}
		String firstName = user.getFirstName() == null ? "" : user.getFirstName().trim();
		String lastName = user.getLastName() == null ? "" : user.getLastName().trim();
		String full = (firstName + " " + lastName).trim();
		return full.isEmpty() ? user.getEmail() : full;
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

	private static void validateTarget(Integer target, String field) {
		if (target != null && target < 0) throw new ValidationException(field, "doit être >= 0");
	}

	private static String normalizeCurrency(String value) {
		String currency = trimToNull(value);
		return currency == null ? null : currency.toUpperCase(Locale.ROOT);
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
		// Flush avant reinsertion : evite un conflit avec les index uniques de zones
		// lorsque la meme zone est conservee d'un remplacement a l'autre.
		zoneRepository.flush();
		if (request != null && request.zones() != null) {
			saveZones(project, request.zones());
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
		User user = requireUserInOrganization(request.userId(), project.getOrganization().getId(), "userId");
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
		period.requireRange(project.getId(), a.getStartDate(), a.getEndDate(), "startDate",
				"L'affectation à l'équipe");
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

	private void saveZones(ProjectRef project, List<ProjectZoneInput> inputs) {
		Set<String> seen = new HashSet<>();
		for (ProjectZoneInput in : inputs) {
			if (in == null) {
				continue;
			}
			ProjectZone zone = buildZone(project, in);
			if (seen.add(zoneKey(zone))) {
				zoneRepository.save(zone);
			}
		}
	}

	/**
	 * Stocke uniquement le niveau le plus profond. Les niveaux ancetres
	 * eventuellement fournis servent a verifier que la chaine geographique est
	 * coherente.
	 */
	private ProjectZone buildZone(ProjectRef project, ProjectZoneInput in) {
		int count = (in.regionId() != null ? 1 : 0) + (in.departmentId() != null ? 1 : 0)
				+ (in.communeId() != null ? 1 : 0) + (in.villageId() != null ? 1 : 0);
		if (count == 0) {
			throw new ValidationException("zones", "au moins un niveau géographique doit être renseigné");
		}
		ProjectZone zone = new ProjectZone(project);
		if (in.villageId() != null) {
			Village village = villageRepository.findById(in.villageId())
					.orElseThrow(() -> new ValidationException("villageId", "village introuvable"));
			Commune commune = village.getCommune();
			Department department = commune.getDepartment();
			Region region = department.getRegion();
			requireMatching(in.communeId(), commune.getId(), "communeId");
			requireMatching(in.departmentId(), department.getId(), "departmentId");
			requireMatching(in.regionId(), region.getId(), "regionId");
			zone.setVillage(village);
			return zone;
		}
		if (in.communeId() != null) {
			Commune commune = communeRepository.findById(in.communeId())
					.orElseThrow(() -> new ValidationException("communeId", "commune introuvable"));
			Department department = commune.getDepartment();
			Region region = department.getRegion();
			requireMatching(in.departmentId(), department.getId(), "departmentId");
			requireMatching(in.regionId(), region.getId(), "regionId");
			zone.setCommune(commune);
			return zone;
		}
		if (in.departmentId() != null) {
			Department department = departmentRepository.findById(in.departmentId())
					.orElseThrow(() -> new ValidationException("departmentId", "département introuvable"));
			requireMatching(in.regionId(), department.getRegion().getId(), "regionId");
			zone.setDepartment(department);
			return zone;
		}
		Region region = regionRepository.findById(in.regionId())
				.orElseThrow(() -> new ValidationException("regionId", "région introuvable"));
		zone.setRegion(region);
		return zone;
	}

	private static void requireMatching(UUID provided, UUID actual, String field) {
		if (provided != null && !provided.equals(actual)) {
			throw new ValidationException(field, "combinaison géographique incohérente");
		}
	}

	private static String zoneKey(ProjectZone zone) {
		if (zone.getVillage() != null) return "VILLAGE:" + zone.getVillage().getId();
		if (zone.getCommune() != null) return "COMMUNE:" + zone.getCommune().getId();
		if (zone.getDepartment() != null) return "DEPARTMENT:" + zone.getDepartment().getId();
		return "REGION:" + zone.getRegion().getId();
	}

	private ProjectZoneView toZoneView(ProjectZone z) {
		String level;
		Region region;
		Department department = null;
		Commune commune = null;
		Village village = null;
		if (z.getVillage() != null) {
			village = z.getVillage();
			commune = village.getCommune();
			department = commune.getDepartment();
			region = department.getRegion();
			level = "VILLAGE";
		}
		else if (z.getCommune() != null) {
			commune = z.getCommune();
			department = commune.getDepartment();
			region = department.getRegion();
			level = "COMMUNE";
		}
		else if (z.getDepartment() != null) {
			department = z.getDepartment();
			region = department.getRegion();
			level = "DEPARTMENT";
		}
		else {
			region = z.getRegion();
			level = region == null ? null : "REGION";
		}
		return new ProjectZoneView(z.getId(), level,
				region == null ? null : region.getId(), region == null ? null : region.getCode(),
				region == null ? null : region.getName(),
				department == null ? null : department.getId(), department == null ? null : department.getCode(),
				department == null ? null : department.getName(),
				commune == null ? null : commune.getId(), commune == null ? null : commune.getCode(),
				commune == null ? null : commune.getName(),
				village == null ? null : village.getId(), village == null ? null : village.getCode(),
				village == null ? null : village.getName());
	}

	private ProjectTeamView toTeamView(ProjectTeamAssignment a) {
		User user = a.getUser();
		return new ProjectTeamView(a.getId(), user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(),
				a.getRoleLabel() != null ? a.getRoleLabel() : period.roleName(user.getId()),
				a.getZone() == null ? null : a.getZone().getId(),
				a.getStartDate(), a.getEndDate(), a.isActive());
	}


	@Transactional(readOnly = true)
	public List<ProjectStructureNodeView> structure(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return loadStructure(projectId);
	}

	@Transactional(readOnly = true)
	public List<AxisView> listAxes(AuthenticatedUser actor, UUID projectId) {
		requireProject(actor, projectId);
		return axisRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId).stream()
				.map(this::toAxisView).toList();
	}

	@Transactional
	public AxisView createAxis(AuthenticatedUser actor, UUID projectId, CreateAxisRequest request, String ip, String userAgent) {
		ProjectRef project = requireProject(actor, projectId);
		requireNotClosed(project);
		ProjectAxis axis = new ProjectAxis(project, requireNonBlank(request.name(), "name"));
		axis.setCode(trimToNull(request.code()));
		axis.setDescription(trimToNull(request.description()));
		axis.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
		axisRepository.save(axis);
		audit(actor.userId(), "PROJECT_AXIS_CREATED", null, "{\"axisId\":\"" + axis.getId() + "\"}",
				project.getId().toString(), ip, userAgent);
		return toAxisView(axis);
	}

	@Transactional
	public AxisView updateAxis(AuthenticatedUser actor, UUID axisId, UpdateAxisRequest request, String ip, String userAgent) {
		ProjectAxis axis = axisRepository.findById(axisId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, axis.getProject().getId());
		requireNotClosed(project);
		if (request.name() != null) axis.setName(requireNonBlank(request.name(), "name"));
		if (request.code() != null) axis.setCode(trimToNull(request.code()));
		if (request.description() != null) axis.setDescription(trimToNull(request.description()));
		if (request.sortOrder() != null) axis.setSortOrder(request.sortOrder());
		axisRepository.save(axis);
		audit(actor.userId(), "PROJECT_AXIS_UPDATED", null, "{\"axisId\":\"" + axis.getId() + "\"}",
				project.getId().toString(), ip, userAgent);
		return toAxisView(axis);
	}

	@Transactional
	public void deleteAxis(AuthenticatedUser actor, UUID axisId, String ip, String userAgent) {
		ProjectAxis axis = axisRepository.findById(axisId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, axis.getProject().getId());
		requireNotClosed(project);
		if (componentRepository.existsByAxisId(axisId)) {
			throw new ConflictException("Impossible de supprimer un axe contenant des composantes.");
		}
		axisRepository.delete(axis);
		audit(actor.userId(), "PROJECT_AXIS_DELETED", null, "{\"axisId\":\"" + axisId + "\"}",
				project.getId().toString(), ip, userAgent);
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
		c.setBudget(requireBudget(request.budget(), "budget"));
		if (request.axisId() != null) {
			c.setAxis(requireAxisInProject(request.axisId(), projectId));
		}
		componentRepository.save(c);
		requireProjectBudgetCoversComponents(project);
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
		if (request.budget() != null) c.setBudget(requireBudget(request.budget(), "budget"));
		if (request.axisId() != null) c.setAxis(requireAxisInProject(request.axisId(), project.getId()));
		else if (Boolean.TRUE.equals(request.detachAxis())) c.setAxis(null);
		componentRepository.save(c);
		requireComponentBudgetCoversSubcomponents(c);
		requireProjectBudgetCoversComponents(project);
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
		s.setBudget(requireBudget(request.budget(), "budget"));
		subcomponentRepository.save(s);
		requireComponentBudgetCoversSubcomponents(c);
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
		if (request.budget() != null) s.setBudget(requireBudget(request.budget(), "budget"));
		ProjectComponent previous = s.getComponent();
		if (request.componentId() != null && !request.componentId().equals(previous.getId())) {
			ProjectComponent target = componentRepository.findById(request.componentId())
					.filter(component -> component.getProject().getId().equals(project.getId()))
					.orElseThrow(() -> new ValidationException("componentId", "composante hors projet"));
			s.setComponent(target);
		}
		subcomponentRepository.save(s);
		requireComponentBudgetCoversSubcomponents(s.getComponent());
		audit(actor.userId(), "PROJECT_SUBCOMPONENT_UPDATED", null, "{\"subcomponentId\":\""+s.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toSubcomponentView(s);
	}

	@Transactional
	public void deleteComponent(AuthenticatedUser actor, UUID componentId, String ip, String userAgent) {
		ProjectComponent c = componentRepository.findById(componentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, c.getProject().getId());
		requireNotClosed(project);
		if (subcomponentRepository.existsByComponentId(componentId)) {
			throw new ConflictException("Impossible de supprimer une composante contenant des sous-composantes.");
		}
		componentRepository.delete(c);
		audit(actor.userId(), "PROJECT_COMPONENT_DELETED", null, "{\"componentId\":\""+componentId+"\"}", project.getId().toString(), ip, userAgent);
	}

	@Transactional
	public void deleteSubcomponent(AuthenticatedUser actor, UUID subcomponentId, String ip, String userAgent) {
		ProjectSubcomponent s = subcomponentRepository.findById(subcomponentId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, s.getComponent().getProject().getId());
		requireNotClosed(project);
		if (activityRepository.existsBySubcomponentId(subcomponentId)) {
			throw new ConflictException("Impossible de supprimer une sous-composante contenant des activités.");
		}
		subcomponentRepository.delete(s);
		audit(actor.userId(), "PROJECT_SUBCOMPONENT_DELETED", null, "{\"subcomponentId\":\""+subcomponentId+"\"}", project.getId().toString(), ip, userAgent);
	}

	@Transactional(readOnly = true)
	public Page<ActivityView> listActivities(AuthenticatedUser actor, UUID projectId, Pageable pageable) {
		requireProject(actor, projectId);
		Page<ProjectActivity> page = activityRepository.findByProjectId(projectId, pageable);
		List<UUID> activityIds = page.getContent().stream().map(ProjectActivity::getId).toList();
		Map<UUID, List<ActivityProgress>> progressesByActivity = activityIds.isEmpty()
				? Map.of()
				: activityProgressRepository.findByActivityIdInOrderByReportedAtDescCreatedAtDesc(activityIds).stream()
						.collect(Collectors.groupingBy(progress -> progress.getActivity().getId()));
		return page.map(activity -> toActivityView(activity,
				progressesByActivity.getOrDefault(activity.getId(), List.of())));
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
		period.requireRange(project.getId(), a.getStartDate(), a.getEndDate(), "startDate", "L'activité");
		if (request.quantity() != null && request.quantity().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("quantity", "doit être >= 0");
		a.setQuantity(request.quantity()); a.setUnit(trimToNull(request.unit()));
		if (request.responsibleId() != null) a.setResponsible(requireUserInOrganization(request.responsibleId(), project.getOrganization().getId(), "responsibleId"));
				if (request.weight() != null) { if (request.weight().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("weight","doit \u00eatre >= 0"); a.setWeight(request.weight()); }
		applyPlannedBudget(a, request.plannedBudgetAmount(), request.plannedBudgetCurrency());
		applyActivityTrackingFields(a, project, request.zoneId(), request.actualStartDate(), request.actualEndDate(),
				request.evidenceDocumentIds(), request.blocked(), request.blockedReason());
		activityRepository.save(a);
		requireSubcomponentBudgetCoversActivities(sub, a.getId());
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
		period.requireRange(project.getId(), a.getStartDate(), a.getEndDate(), "startDate", "L'activité");
		if (request.quantity() != null) { if (request.quantity().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("quantity","doit être >= 0"); a.setQuantity(request.quantity()); }
		if (request.unit() != null) a.setUnit(trimToNull(request.unit()));
		if (request.responsibleId() != null) a.setResponsible(requireUserInOrganization(request.responsibleId(), project.getOrganization().getId(), "responsibleId"));
				if (request.weight() != null) { if (request.weight().compareTo(java.math.BigDecimal.ZERO) < 0) throw new ValidationException("weight","doit \u00eatre >= 0"); a.setWeight(request.weight()); }
		applyPlannedBudget(a, request.plannedBudgetAmount(), request.plannedBudgetCurrency());
		applyActivityTrackingFields(a, project, request.zoneId(), request.actualStartDate(), request.actualEndDate(),
				request.evidenceDocumentIds(), request.blocked(), request.blockedReason());
		activityRepository.save(a);
		requireSubcomponentBudgetCoversActivities(a.getSubcomponent(), a.getId());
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
		User user = requireUserInOrganization(request.userId(), project.getOrganization().getId(), "userId");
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
				period.requireRange(project.getId(), item.getStartDate(), item.getEndDate(), "items",
						"Le jalon « " + item.getLabel() + " »");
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
		ProjectObjectiveType type = parseObjectiveType(request.type());
		String text = requireNonBlank(request.text(), "text");
		if (type == ProjectObjectiveType.GENERAL) {
			ProjectObjective existing = objectiveRepository
					.findByProjectIdAndTypeOrderBySortOrderAsc(projectId, ProjectObjectiveType.GENERAL).stream()
					.findFirst().orElse(null);
			if (existing != null) {
				existing.setText(text);
				if (request.sortOrder() != null) existing.setSortOrder(request.sortOrder());
				objectiveRepository.save(existing);
				project.setGeneralObjective(text);
				projectRepository.save(project);
				audit(actor.userId(), "PROJECT_OBJECTIVE_UPDATED", null, "{\"objectiveId\":\""+existing.getId()+"\"}", project.getId().toString(), ip, userAgent);
				return toObjectiveView(existing);
			}
		}
		ProjectObjective o = new ProjectObjective(project, type, text);
		o.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
		objectiveRepository.save(o);
		if (type == ProjectObjectiveType.GENERAL) {
			project.setGeneralObjective(text);
			projectRepository.save(project);
		}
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
		if (o.getType() == ProjectObjectiveType.GENERAL) {
			project.setGeneralObjective(trimToNull(o.getText()));
			projectRepository.save(project);
		}
		audit(actor.userId(), "PROJECT_OBJECTIVE_UPDATED", null, "{\"objectiveId\":\""+o.getId()+"\"}", project.getId().toString(), ip, userAgent);
		return toObjectiveView(o);
	}

	@Transactional(readOnly = true)
	public ProjectSummaryView summary(AuthenticatedUser actor, UUID projectId) {
		ProjectRef p = requireProject(actor, projectId);
		long components = componentRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId).size();
		List<ProjectActivity> activities = activityRepository.findByProjectId(projectId);
		long team = teamAssignmentRepository.findByProjectId(projectId).stream().filter(ProjectTeamAssignment::isActive).count();
		long zones = zoneRepository.findByProjectId(projectId).size();
		long objectives = objectiveRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId).size();
		long completedActivities = activities.stream().filter(a -> "ACHEVEE".equals(a.getStatus())).count();
		java.util.Map<String, Object> indicators = new java.util.LinkedHashMap<>();
		indicators.put("activitiesTotal", (long) activities.size());
		indicators.put("activitiesCompleted", completedActivities);
		indicators.put("activitiesRunning", activities.size() - completedActivities);
		return new ProjectSummaryView(p.getId(), p.getCode(), p.getName(), p.getStatus().name(), components,
				activities.size(), team, zones, objectives, p.getBudgetAmount(), p.getCurrency(),
				p.getBeneficiariesTarget(), indicators);
	}

	private void requireNotClosed(ProjectRef project) {
		if (project.getStatus() == ProjectStatus.CLOTURE) throw new ConflictException("Projet clôturé : modification non autorisée.");
	}

	private ComponentView toComponentView(ProjectComponent c) { return new ComponentView(c.getId(), c.getProject().getId(), c.getCode(), c.getName(), c.getDescription(), c.getSortOrder(), c.getAxis() == null ? null : c.getAxis().getId(), budgetOf(c)); }
	private SubcomponentView toSubcomponentView(ProjectSubcomponent s) { return new SubcomponentView(s.getId(), s.getComponent().getId(), s.getCode(), s.getName(), s.getDescription(), s.getSortOrder(), budgetOf(s)); }

	private static BigDecimal budgetOf(ProjectComponent component) { return component.getBudget() == null ? BigDecimal.ZERO : component.getBudget(); }
	private static BigDecimal budgetOf(ProjectSubcomponent subcomponent) { return subcomponent.getBudget() == null ? BigDecimal.ZERO : subcomponent.getBudget(); }

	private static BigDecimal requireBudget(BigDecimal budget, String field) {
		if (budget == null) {
			return BigDecimal.ZERO;
		}
		if (budget.signum() < 0) {
			throw new ValidationException(field, "le budget doit etre positif ou nul");
		}
		return budget;
	}

	private AxisView toAxisView(ProjectAxis axis) {
		return new AxisView(axis.getId(), axis.getProject().getId(), axis.getCode(), axis.getName(),
				axis.getDescription(), axis.getSortOrder());
	}

	private ProjectAxis requireAxisInProject(UUID axisId, UUID projectId) {
		return axisRepository.findByIdAndProjectId(axisId, projectId)
				.orElseThrow(() -> new NotFoundException("Axe introuvable."));
	}

	/** Somme des budgets des composantes du projet, axes inclus (les axes n'en portent pas). */
	private BigDecimal allocatedComponentBudget(UUID projectId) {
		return componentRepository.findByProjectIdOrderBySortOrderAscCreatedAtAsc(projectId).stream()
				.map(ProjectService::budgetOf).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	/**
	 * Verifie que la somme des budgets de composantes ne depasse pas le budget du
	 * projet (B24). Levee d'une 422 BUDGET_OVERFLOW, bloquante cote formulaire.
	 */
	private void requireProjectBudgetCoversComponents(ProjectRef project) {
		BigDecimal allocated = allocatedComponentBudget(project.getId());
		BigDecimal available = project.getBudgetAmount() == null ? BigDecimal.ZERO : project.getBudgetAmount();
		if (allocated.compareTo(available) > 0) {
			throw new ApiException(ErrorCode.BUDGET_OVERFLOW, "Les budgets des composantes (" + allocated
					+ ") depassent le budget du projet (" + available + ").");
		}
	}

	/** Verifie que la somme des budgets de sous-composantes ne depasse pas la composante. */
	private void requireComponentBudgetCoversSubcomponents(ProjectComponent component) {
		BigDecimal allocated = subcomponentRepository.findByComponentIdOrderBySortOrderAscCreatedAtAsc(component.getId())
				.stream().map(ProjectService::budgetOf).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (allocated.compareTo(budgetOf(component)) > 0) {
			throw new ApiException(ErrorCode.BUDGET_OVERFLOW, "Les budgets des sous-composantes (" + allocated
					+ ") depassent le budget de la composante (" + budgetOf(component) + ").");
		}
	}

	@Transactional
	public ActivityView completeActivity(AuthenticatedUser actor, UUID activityId, ActivityLifecycleRequest request, String ip, String userAgent) {
		ProjectActivity a = activityRepository.findById(activityId).orElseThrow(() -> new NotFoundException(NOT_FOUND));
		ProjectRef project = requireProject(actor, a.getProject().getId());
		requireNotClosed(project);
		requireCompletionConditions(a);
		a.setStatus("ACHEVEE");
		a.setCompletedAt(Instant.now());
		a.setCancelledReason(null);
		if (a.getActualEndDate() == null) a.setActualEndDate(java.time.LocalDate.now());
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
		return toDetail(actor, project);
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
		evidenceGuard.requireUsable(request.evidenceDocumentIds(), project);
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
		evidenceGuard.requireUsable(request.evidenceDocumentIds(), project);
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
		evidenceGuard.requireUsable(request == null ? null : request.evidenceDocumentIds(), project);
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
	private void applyActivityTrackingFields(ProjectActivity a, ProjectRef project, UUID zoneId, LocalDate actualStartDate,
			LocalDate actualEndDate, List<UUID> evidenceDocumentIds, Boolean blocked, String blockedReason) {
		if (zoneId != null) {
			ProjectZone zone = zoneRepository.findById(zoneId).orElseThrow(() -> new ValidationException("zoneId", "zone introuvable"));
			if (!zone.getProject().getId().equals(project.getId())) throw new ValidationException("zoneId", "zone hors projet");
			a.setZone(zone);
		}
		if (actualStartDate != null) a.setActualStartDate(actualStartDate);
		if (actualEndDate != null) a.setActualEndDate(actualEndDate);
		if (a.getActualStartDate() != null && a.getActualEndDate() != null && a.getActualEndDate().isBefore(a.getActualStartDate()))
			throw new ValidationException("actualEndDate", "doit être >= date de début réelle");
		evidenceGuard.requireUsable(evidenceDocumentIds, project);
		if (evidenceDocumentIds != null) a.setEvidenceDocumentIds(toJsonIds(evidenceDocumentIds));
		if (blocked != null) a.setBlocked(blocked);
		if (blockedReason != null) a.setBlockedReason(trimToNull(blockedReason));
		if (a.isBlocked() && (a.getBlockedReason() == null || a.getBlockedReason().isBlank()))
			throw new ValidationException("blockedReason", "requis lorsque l'activité est bloquée");
	}

	/**
	 * Conditions metier de cloture d'une activite : tous les jalons actifs doivent
	 * etre termines et, si une quantite planifiee est renseignee, la quantite
	 * validee doit l'atteindre. Evite qu'une activite soit declaree achevee sans
	 * realisation physique coherente (M5).
	 */
	private void requireCompletionConditions(ProjectActivity a) {
		List<ActivityMilestone> milestones = milestoneRepository
				.findByActivityIdAndActiveTrueOrderByPlannedDateAscCreatedAtAsc(a.getId());
		boolean pendingMilestone = milestones.stream().anyMatch(m -> m.getCompletedAt() == null);
		if (pendingMilestone) throw new ConflictException("Tous les jalons de l'activité doivent être terminés.");
		if (a.getQuantity() != null && a.getQuantity().compareTo(java.math.BigDecimal.ZERO) > 0) {
			java.math.BigDecimal validated = ProgressTotals.validatedQuantity(
					activityProgressRepository.findByActivityIdOrderByReportedAtDescCreatedAtDesc(a.getId()));
			if (validated.compareTo(a.getQuantity()) < 0) {
				throw new ConflictException("Quantité validée insuffisante (" + validated.stripTrailingZeros().toPlainString()
						+ " / " + a.getQuantity().stripTrailingZeros().toPlainString() + ").");
			}
		}
	}

	private ActivityView toActivityView(ProjectActivity a) {
		return toActivityView(a, activityProgressRepository
				.findByActivityIdOrderByReportedAtDescCreatedAtDesc(a.getId()));
	}

	private ActivityView toActivityView(ProjectActivity a, List<ActivityProgress> progresses) {
		BigDecimal validated = ProgressTotals.validatedQuantity(progresses);
		BigDecimal remaining = a.getQuantity() == null ? null
				: a.getQuantity().subtract(validated).max(BigDecimal.ZERO);
		BigDecimal completionRate = a.getQuantity() == null
				|| a.getQuantity().compareTo(BigDecimal.ZERO) <= 0 ? null
				: validated.multiply(BigDecimal.valueOf(100)).divide(a.getQuantity(), 2, RoundingMode.HALF_UP);
		return new ActivityView(a.getId(), a.getProject().getId(), a.getSubcomponent().getId(), a.getCode(), a.getName(), a.getDescription(),
				a.getStatus(), a.getStartDate(), a.getEndDate(), a.getActualStartDate(), a.getActualEndDate(),
				a.getQuantity(), a.getUnit(), a.getResponsible() == null ? null : a.getResponsible().getId(),
				a.getZone() == null ? null : a.getZone().getId(), a.getWeight(), a.getCompletedAt(),
				a.getCancelledReason(), parseJsonIds(a.getEvidenceDocumentIds()), a.isBlocked(), a.getBlockedReason(),
				validated, remaining, completionRate,
				a.getPlannedBudgetAmount(), a.getPlannedBudgetCurrency());
	}

	private void applyPlannedBudget(ProjectActivity activity, BigDecimal amount, String currency) {
		if (amount != null) {
			if (amount.compareTo(BigDecimal.ZERO) < 0) throw new ValidationException("plannedBudgetAmount", "doit \u00eatre >= 0");
			activity.setPlannedBudgetAmount(amount);
		}
		if (currency != null) {
			String c = currency.trim();
			activity.setPlannedBudgetCurrency(c.isEmpty() ? null : c.toUpperCase(Locale.ROOT));
		}
	}

	private void requireSubcomponentBudgetCoversActivities(ProjectSubcomponent subcomponent, UUID currentActivityId) {
		BigDecimal subBudget = budgetOf(subcomponent);
		if (subBudget == null) return;
		BigDecimal allocated = activityRepository.findByProjectId(subcomponent.getComponent().getProject().getId(), Pageable.unpaged()).getContent().stream()
				.filter(a -> a.getSubcomponent() != null && a.getSubcomponent().getId().equals(subcomponent.getId()))
				.map(a -> a.getPlannedBudgetAmount() == null ? BigDecimal.ZERO : a.getPlannedBudgetAmount())
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		if (allocated.compareTo(subBudget) > 0) {
			throw new ApiException(ErrorCode.BUDGET_OVERFLOW, "Les budgets planifi\u00e9s des activit\u00e9s (" + allocated
					+ ") d\u00e9passent le budget de la sous-composante (" + subBudget + ").");
		}
	}
	private ActivityAssignmentView toActivityAssignmentView(ProjectActivityAssignment a) {
		User user = a.getUser();
		return new ActivityAssignmentView(a.getId(), a.getActivity().getId(), user.getId(), user.getEmail(),
				user.getFirstName(), user.getLastName(), a.getRoleLabel(),
				a.getZone() == null ? null : a.getZone().getId(), a.getStartDate(), a.getEndDate(), a.isActive());
	}
	private CalendarItemView toCalendarView(ProjectCalendarItem i) { return new CalendarItemView(i.getId(), i.getLabel(), i.getDescription(), i.getStartDate(), i.getEndDate(), i.isMilestone(), i.getSortOrder()); }
	private ObjectiveView toObjectiveView(ProjectObjective o) { return new ObjectiveView(o.getId(), o.getType().name(), o.getText(), o.getSortOrder()); }

}
