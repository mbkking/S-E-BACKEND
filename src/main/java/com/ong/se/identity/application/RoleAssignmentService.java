package com.ong.se.identity.application;

import java.util.Objects;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.security.ZoneScope;
import com.ong.se.identity.api.dto.AssignRoleRequest;
import com.ong.se.identity.api.dto.AssignmentView;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.organization.infrastructure.OrganizationRepository;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;
import com.ong.se.reference.infrastructure.persistence.CommuneRepository;
import com.ong.se.reference.infrastructure.persistence.DepartmentRepository;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;

/**
 * Affectation et retrait de rôles contextualisés (E6, U-04/U-05) : le périmètre
 * de la nouvelle affectation (organisation, projet, au plus un niveau
 * géographique — B-02/B-03) doit être couvert par le périmètre de l'appelant
 * (refus par défaut, B-12). Chaque changement effectif incrémente
 * {@code authz_version} de la cible (N-06) et le retrait est soumis à
 * l'invariant du dernier administrateur (B-10).
 */
@Service
public class RoleAssignmentService {

	public static final String ACTION_ROLE_ASSIGNED = "USER_ROLE_ASSIGNED";

	public static final String ACTION_ROLE_REVOKED = "USER_ROLE_REVOKED";

	static final String ENTITY_USER = "USER";

	/** Détail identique pour « hors périmètre » et « inexistant » (B-12). */
	private static final String NOT_FOUND_DETAIL = "Ressource introuvable.";

	private final UserRepository userRepository;

	private final RoleRepository roleRepository;

	private final UserRoleAssignmentRepository assignmentRepository;

	private final OrganizationRepository organizationRepository;

	private final ProjectRefRepository projectRepository;

	private final RegionRepository regionRepository;

	private final DepartmentRepository departmentRepository;

	private final CommuneRepository communeRepository;

	private final VillageRepository villageRepository;

	private final AuditService auditService;

	private final ScopeGuard scopeGuard;

	private final AuthorizationVersionService authorizationVersionService;

	private final LastRoleAdministratorGuard lastRoleAdministratorGuard;

	public RoleAssignmentService(UserRepository userRepository, RoleRepository roleRepository,
			UserRoleAssignmentRepository assignmentRepository, OrganizationRepository organizationRepository,
			ProjectRefRepository projectRepository, RegionRepository regionRepository,
			DepartmentRepository departmentRepository, CommuneRepository communeRepository,
			VillageRepository villageRepository, AuditService auditService, ScopeGuard scopeGuard,
			AuthorizationVersionService authorizationVersionService,
			LastRoleAdministratorGuard lastRoleAdministratorGuard) {
		this.userRepository = userRepository;
		this.roleRepository = roleRepository;
		this.assignmentRepository = assignmentRepository;
		this.organizationRepository = organizationRepository;
		this.projectRepository = projectRepository;
		this.regionRepository = regionRepository;
		this.departmentRepository = departmentRepository;
		this.communeRepository = communeRepository;
		this.villageRepository = villageRepository;
		this.auditService = auditService;
		this.scopeGuard = scopeGuard;
		this.authorizationVersionService = authorizationVersionService;
		this.lastRoleAdministratorGuard = lastRoleAdministratorGuard;
	}

	/**
	 * Affectation d'un rôle (U-04) : rôle et périmètre validés, doublon refusé
	 * (409), droits de la cible invalidés (N-06) et changement journalisé.
	 */
	@Transactional
	public AssignmentView assign(AuthenticatedUser actor, UUID userId, AssignRoleRequest request, String ip,
			String userAgent) {
		User target = requireTarget(actor, userId);
		Role role = roleRepository.findById(request.roleId()).orElseThrow(RoleAssignmentService::notFound);

		UUID organizationId = request.organizationId() != null ? request.organizationId()
				: target.getOrganization().getId();
		scopeGuard.requireOrganization(actor.userId(), organizationId);
		Organization organization = organizationRepository.findById(organizationId)
				.orElseThrow(RoleAssignmentService::notFound);

		ProjectRef project = null;
		if (request.projectId() != null) {
			project = projectRepository.findById(request.projectId()).orElseThrow(
					() -> new ValidationException("projectId", "projet introuvable"));
			if (!organizationId.equals(project.getOrganization().getId())) {
				throw new ValidationException("projectId",
						"le projet n'appartient pas à l'organisation de l'affectation");
			}
			scopeGuard.requireProject(actor.userId(), project.getId());
		}

		long zoneLevels = countZoneLevels(request);
		if (zoneLevels > 1) {
			throw new ValidationException("zone",
					"un seul niveau géographique au plus (région, département, commune ou village)");
		}
		Region region = null;
		Department department = null;
		Commune commune = null;
		Village village = null;
		if (zoneLevels == 1) {
			ZoneScope zone = new ZoneScope(request.regionId(), request.departmentId(), request.communeId(),
					request.villageId());
			// Existence ET couverture : une zone inconnue ou hors périmètre de
			// l'appelant est un 404 identique (B-12).
			scopeGuard.requireZone(actor.userId(), zone);
			region = request.regionId() != null
					? regionRepository.findById(request.regionId()).orElseThrow(RoleAssignmentService::notFound)
					: null;
			department = request.departmentId() != null
					? departmentRepository.findById(request.departmentId()).orElseThrow(RoleAssignmentService::notFound)
					: null;
			commune = request.communeId() != null
					? communeRepository.findById(request.communeId()).orElseThrow(RoleAssignmentService::notFound)
					: null;
			village = request.villageId() != null
					? villageRepository.findById(request.villageId()).orElseThrow(RoleAssignmentService::notFound)
					: null;
		}

		for (UserRoleAssignment existing : assignmentRepository.findByUserId(userId)) {
			if (sameScope(existing, role, organizationId, project, region, department, commune, village)) {
				throw new ConflictException("Cette affectation de rôle existe déjà.");
			}
		}

		UserRoleAssignment assignment = new UserRoleAssignment(target, role, organization, project, region, department,
				commune, village, actor.userId());
		assignmentRepository.save(assignment);
		authorizationVersionService.bump(target.getId());

		auditService.record(AuditService.ACTOR_USER, actor.userId(), ACTION_ROLE_ASSIGNED,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_USER, target.getId().toString(), null,
				scopeJson(role, organizationId, project, region, department, commune, village), ip, userAgent);
		return AssignmentViews.of(assignment);
	}

	/**
	 * Retrait d'une affectation (U-05) : hors périmètre ou inconnue → 404,
	 * dernier porteur du droit d'administration des rôles → 409 (B-10), puis
	 * suppression et invalidation des droits de la cible (N-06).
	 */
	@Transactional
	public void revoke(AuthenticatedUser actor, UUID userId, UUID assignmentId, String ip, String userAgent) {
		UserRoleAssignment assignment = assignmentId == null ? null
				: assignmentRepository.findById(assignmentId).orElse(null);
		if (assignment == null || !assignment.getUser().getId().equals(userId)) {
			throw notFound();
		}
		scopeGuard.requireOrganization(actor.userId(), assignment.getOrganization().getId());

		User target = assignment.getUser();
		lastRoleAdministratorGuard.ensureAssignmentRemovalKeepsRoleAdministrator(target, assignment.getId(),
				ACTION_ROLE_REVOKED, ip, userAgent);

		String beforeData = scopeJson(assignment.getRole(), assignment.getOrganization().getId(),
				assignment.getProject(), assignment.getRegion(), assignment.getDepartment(), assignment.getCommune(),
				assignment.getVillage());
		assignmentRepository.delete(assignment);
		authorizationVersionService.bump(target.getId());

		auditService.record(AuditService.ACTOR_USER, actor.userId(), ACTION_ROLE_REVOKED,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_USER, target.getId().toString(), beforeData, null, ip,
				userAgent);
	}

	// ---------------------------------------------------------------------
	// Périmètre et chargement
	// ---------------------------------------------------------------------

	private User requireTarget(AuthenticatedUser actor, UUID userId) {
		User user = userId == null ? null : userRepository.findById(userId).orElse(null);
		if (user == null) {
			throw notFound();
		}
		scopeGuard.requireOrganization(actor.userId(), user.getOrganization().getId());
		return user;
	}

	private static NotFoundException notFound() {
		return new NotFoundException(NOT_FOUND_DETAIL);
	}

	private static long countZoneLevels(AssignRoleRequest request) {
		long levels = 0;
		if (request.regionId() != null) {
			levels++;
		}
		if (request.departmentId() != null) {
			levels++;
		}
		if (request.communeId() != null) {
			levels++;
		}
		if (request.villageId() != null) {
			levels++;
		}
		return levels;
	}

	private static boolean sameScope(UserRoleAssignment existing, Role role, UUID organizationId, ProjectRef project,
			Region region, Department department, Commune commune, Village village) {
		return existing.getRole().getId().equals(role.getId())
				&& existing.getOrganization().getId().equals(organizationId)
				&& Objects.equals(AssignmentViews.idOf(existing.getProject()), AssignmentViews.idOf(project))
				&& Objects.equals(AssignmentViews.idOf(existing.getRegion()), AssignmentViews.idOf(region))
				&& Objects.equals(AssignmentViews.idOf(existing.getDepartment()), AssignmentViews.idOf(department))
				&& Objects.equals(AssignmentViews.idOf(existing.getCommune()), AssignmentViews.idOf(commune))
				&& Objects.equals(AssignmentViews.idOf(existing.getVillage()), AssignmentViews.idOf(village));
	}

	/** Périmètre minimalisé (D-05) : codes et identifiants techniques, aucune PII. */
	private static String scopeJson(Role role, UUID organizationId, ProjectRef project, Region region,
			Department department, Commune commune, Village village) {
		StringBuilder json = new StringBuilder("{\"roleCode\":\"").append(role.getCode())
				.append("\",\"organizationId\":\"").append(organizationId).append('"');
		appendId(json, "projectId", AssignmentViews.idOf(project));
		appendId(json, "regionId", AssignmentViews.idOf(region));
		appendId(json, "departmentId", AssignmentViews.idOf(department));
		appendId(json, "communeId", AssignmentViews.idOf(commune));
		appendId(json, "villageId", AssignmentViews.idOf(village));
		return json.append('}').toString();
	}

	private static void appendId(StringBuilder json, String field, UUID value) {
		if (value != null) {
			json.append(",\"").append(field).append("\":\"").append(value).append('"');
		}
	}
}
