// Classe Java PerimeterScopeGuard du backend S&E.
package com.ong.se.identity.application;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.security.ZoneScope;
import com.ong.se.identity.domain.UserRoleAssignment;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;
import com.ong.se.organization.domain.Organization;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.infrastructure.ProjectRefRepository;
import com.ong.se.project.infrastructure.ProjectShareRepository;
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;
import com.ong.se.reference.infrastructure.persistence.CommuneRepository;
import com.ong.se.reference.infrastructure.persistence.DepartmentRepository;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;

@Service
public class PerimeterScopeGuard implements ScopeGuard {

	private static final String OUT_OF_SCOPE_DETAIL = "Ressource introuvable.";

	private final UserRoleAssignmentRepository assignmentRepository;

	private final ProjectRefRepository projectRepository;

	private final RegionRepository regionRepository;

	private final DepartmentRepository departmentRepository;

	private final CommuneRepository communeRepository;

	private final VillageRepository villageRepository;

	private final ProjectShareRepository projectShareRepository;

	public PerimeterScopeGuard(UserRoleAssignmentRepository assignmentRepository, ProjectRefRepository projectRepository,
			RegionRepository regionRepository, DepartmentRepository departmentRepository,
			CommuneRepository communeRepository, VillageRepository villageRepository,
			ProjectShareRepository projectShareRepository) {
		this.assignmentRepository = assignmentRepository;
		this.projectRepository = projectRepository;
		this.regionRepository = regionRepository;
		this.departmentRepository = departmentRepository;
		this.communeRepository = communeRepository;
		this.villageRepository = villageRepository;
		this.projectShareRepository = projectShareRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public void requireOrganization(UUID userId, UUID organizationId) {
		boolean covered = organizationId != null && assignmentsOf(userId).stream()
				.anyMatch(assignment -> organizationId.equals(idOf(assignment.getOrganization())));
		if (!covered) {
			throw outOfScope();
		}
	}

	@Override
	@Transactional(readOnly = true)
	public void requireProject(UUID userId, UUID projectId) {
		if (projectId == null) {
			throw outOfScope();
		}
		ProjectRef project = projectRepository.findById(projectId).orElse(null);
		if (project == null) {
			throw outOfScope();
		}
		UUID projectOrganizationId = idOf(project.getOrganization());
		boolean covered = assignmentsOf(userId).stream().anyMatch(assignment -> {
			if (assignment.getProject() != null) {
				return projectId.equals(assignment.getProject().getId());
			}

			return projectOrganizationId != null && projectOrganizationId.equals(idOf(assignment.getOrganization()));
		});
		if (!covered) {
			covered = hasActiveShare(userId, projectId);
		}
		if (!covered) {
			throw outOfScope();
		}
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Set<UUID>> projectRestriction(UUID userId) {
		List<UserRoleAssignment> assignments = assignmentsOf(userId);
		if (assignments.isEmpty()) {
			return Optional.empty();
		}
		boolean organizationWide = assignments.stream().anyMatch(assignment -> assignment.getProject() == null);
		if (organizationWide) {
			return Optional.empty();
		}
		Set<UUID> projectIds = assignments.stream()
				.map(UserRoleAssignment::getProject)
				.filter(project -> project != null)
				.map(ProjectRef::getId)
				.collect(Collectors.toUnmodifiableSet());
		return Optional.of(projectIds);
	}

	@Override
	@Transactional(readOnly = true)
	public void requireZone(UUID userId, ZoneScope zone) {
		if (zone == null) {
			throw outOfScope();
		}
		Map<GeoLevel, UUID> ancestors = resolveAncestors(zone);
		boolean covered = assignmentsOf(userId).stream().anyMatch(assignment -> coversZone(assignment, ancestors));
		if (!covered) {
			throw outOfScope();
		}
	}

	private Map<GeoLevel, UUID> resolveAncestors(ZoneScope zone) {
		Map<GeoLevel, UUID> ancestors = new EnumMap<>(GeoLevel.class);
		if (zone.villageId() != null) {
			Village village = villageRepository.findById(zone.villageId()).orElse(null);
			Commune commune = village == null ? null : village.getCommune();
			Department department = commune == null ? null : commune.getDepartment();
			Region region = department == null ? null : department.getRegion();
			put(ancestors, GeoLevel.VILLAGE, village == null ? null : village.getId());
			put(ancestors, GeoLevel.COMMUNE, commune == null ? null : commune.getId());
			put(ancestors, GeoLevel.DEPARTMENT, department == null ? null : department.getId());
			put(ancestors, GeoLevel.REGION, region == null ? null : region.getId());
			requireResolved(ancestors, GeoLevel.VILLAGE);
		}
		else if (zone.communeId() != null) {
			Commune commune = communeRepository.findById(zone.communeId()).orElse(null);
			Department department = commune == null ? null : commune.getDepartment();
			Region region = department == null ? null : department.getRegion();
			put(ancestors, GeoLevel.COMMUNE, commune == null ? null : commune.getId());
			put(ancestors, GeoLevel.DEPARTMENT, department == null ? null : department.getId());
			put(ancestors, GeoLevel.REGION, region == null ? null : region.getId());
			requireResolved(ancestors, GeoLevel.COMMUNE);
		}
		else if (zone.departmentId() != null) {
			Department department = departmentRepository.findById(zone.departmentId()).orElse(null);
			Region region = department == null ? null : department.getRegion();
			put(ancestors, GeoLevel.DEPARTMENT, department == null ? null : department.getId());
			put(ancestors, GeoLevel.REGION, region == null ? null : region.getId());
			requireResolved(ancestors, GeoLevel.DEPARTMENT);
		}
		else {
			Region region = regionRepository.findById(zone.regionId()).orElse(null);
			put(ancestors, GeoLevel.REGION, region == null ? null : region.getId());
			requireResolved(ancestors, GeoLevel.REGION);
		}
		return ancestors;
	}

	private static boolean coversZone(UserRoleAssignment assignment, Map<GeoLevel, UUID> ancestors) {
		boolean noZoneRestriction = assignment.getRegion() == null && assignment.getDepartment() == null
				&& assignment.getCommune() == null && assignment.getVillage() == null;
		if (noZoneRestriction) {
			// Périmètre « organisation » (aucun projet ni zone) : couvre toutes les
			// zones. Sans cette règle, un administrateur organisation ne pouvait pas
			// affecter un rôle restreint à une région (404).
			return assignment.getProject() == null;
		}
		if (assignment.getVillage() != null) {
			return assignment.getVillage().getId().equals(ancestors.get(GeoLevel.VILLAGE));
		}
		if (assignment.getCommune() != null) {
			return assignment.getCommune().getId().equals(ancestors.get(GeoLevel.COMMUNE));
		}
		if (assignment.getDepartment() != null) {
			return assignment.getDepartment().getId().equals(ancestors.get(GeoLevel.DEPARTMENT));
		}
		return assignment.getRegion() != null && assignment.getRegion().getId().equals(ancestors.get(GeoLevel.REGION));
	}

	private List<UserRoleAssignment> assignmentsOf(UUID userId) {
		return userId == null ? List.of() : assignmentRepository.findByUserId(userId);
	}

	private static void put(Map<GeoLevel, UUID> ancestors, GeoLevel level, UUID id) {
		if (id != null) {
			ancestors.put(level, id);
		}
	}

	private static void requireResolved(Map<GeoLevel, UUID> ancestors, GeoLevel target) {
		if (!ancestors.containsKey(target)) {
			throw outOfScope();
		}
	}

	private static UUID idOf(Organization organization) {
		return organization == null ? null : organization.getId();
	}

	private boolean hasActiveShare(UUID userId, UUID projectId) {
		return userId != null && projectShareRepository.findByProjectIdAndUserIdAndRevokedAtIsNull(projectId, userId)
				.filter(share -> share.isActive(java.time.Instant.now()))
				.isPresent();
	}

	private static NotFoundException outOfScope() {
		return new NotFoundException(OUT_OF_SCOPE_DETAIL);
	}

	private enum GeoLevel {
		REGION, DEPARTMENT, COMMUNE, VILLAGE
	}
}
