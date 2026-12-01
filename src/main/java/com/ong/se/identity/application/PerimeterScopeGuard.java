package com.ong.se.identity.application;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;
import com.ong.se.reference.infrastructure.persistence.CommuneRepository;
import com.ong.se.reference.infrastructure.persistence.DepartmentRepository;
import com.ong.se.reference.infrastructure.persistence.RegionRepository;
import com.ong.se.reference.infrastructure.persistence.VillageRepository;

/**
 * Contrôle de périmètre à partir des affectations de rôle (E5, ADR-0003,
 * U-09, B-12).
 *
 * <p><strong>Refus par défaut</strong> : aucune affectation ne couvre la cible
 * ⇒ {@link NotFoundException} 404, avec le même détail qu'une ressource
 * réellement inexistante (anti-énumération).</p>
 *
 * <p>Règles de couverture (choix structurants, <em>À VALIDER</em> en revue —
 * voir ADR-0012) :</p>
 * <ul>
 * <li><strong>Organisation</strong> : l'affectation doit nommer
 * l'organisation cible (chaque affectation porte une organisation
 * obligatoire).</li>
 * <li><strong>Projet</strong> : une affectation de projet couvre ce projet ;
 * une affectation <em>organisation large</em> (sans projet) couvre les projets
 * de son organisation.</li>
 * <li><strong>Zone</strong> : couverture hiérarchique — affectation sur une
 * région ⇒ départements, communes et villages situés dessous ; affectation sur
 * une commune ⇒ ses villages ; à niveau égal, correspondance exacte.</li>
 * </ul>
 */
@Service
public class PerimeterScopeGuard implements ScopeGuard {

	/** Détail identique pour « hors périmètre » et « inexistant » (B-12). */
	private static final String OUT_OF_SCOPE_DETAIL = "Ressource introuvable.";

	private final UserRoleAssignmentRepository assignmentRepository;

	private final ProjectRefRepository projectRepository;

	private final RegionRepository regionRepository;

	private final DepartmentRepository departmentRepository;

	private final CommuneRepository communeRepository;

	private final VillageRepository villageRepository;

	public PerimeterScopeGuard(UserRoleAssignmentRepository assignmentRepository, ProjectRefRepository projectRepository,
			RegionRepository regionRepository, DepartmentRepository departmentRepository,
			CommuneRepository communeRepository, VillageRepository villageRepository) {
		this.assignmentRepository = assignmentRepository;
		this.projectRepository = projectRepository;
		this.regionRepository = regionRepository;
		this.departmentRepository = departmentRepository;
		this.communeRepository = communeRepository;
		this.villageRepository = villageRepository;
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
			// Affectation organisation large : couvre les projets de l'organisation.
			return projectOrganizationId != null && projectOrganizationId.equals(idOf(assignment.getOrganization()));
		});
		if (!covered) {
			throw outOfScope();
		}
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

	/**
	 * Résout le nœud cible et la chaîne de ses ancêtres. Nœud introuvable ⇒
	 * 404 ; ancêtre manquant (intégrité incomplète) ⇒ simplement non couvert,
	 * donc refus.
	 */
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

	private static NotFoundException outOfScope() {
		return new NotFoundException(OUT_OF_SCOPE_DETAIL);
	}

	/** Niveau géographique de la hiérarchie (B-02). */
	private enum GeoLevel {
		REGION, DEPARTMENT, COMMUNE, VILLAGE
	}
}
