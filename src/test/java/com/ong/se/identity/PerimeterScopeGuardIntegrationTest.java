package com.ong.se.identity;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.common.security.ZoneScope;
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
import com.ong.se.support.PostgresIntegrationTest;

/**
 * E5 — périmètres organisation / projet / zone (ADR-0003, U-09, B-12) :
 * couverture par les affectations de rôle, refus par défaut hors périmètre,
 * et 404 « ressource introuvable » identique pour une ressource inexistante.
 */
@SpringBootTest
@Transactional
class PerimeterScopeGuardIntegrationTest extends PostgresIntegrationTest {

	@Autowired
	private ScopeGuard scopeGuard;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private OrganizationRepository organizationRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private UserRoleAssignmentRepository assignmentRepository;

	@Autowired
	private ProjectRefRepository projectRepository;

	@Autowired
	private RegionRepository regionRepository;

	@Autowired
	private DepartmentRepository departmentRepository;

	@Autowired
	private CommuneRepository communeRepository;

	@Autowired
	private VillageRepository villageRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private AuthTestSupport support;

	@BeforeEach
	void setUp() {
		support = new AuthTestSupport(organizationRepository, userRepository, roleRepository, assignmentRepository,
				passwordEncoder);
	}

	@Test
	void organizationPerimeterIsEnforcedWithDefaultDenial() {
		User user = support.newUserWithRole("AGENT");
		UUID ownOrganizationId = user.getOrganization().getId();

		assertDoesNotThrow(() -> scopeGuard.requireOrganization(user.getId(), ownOrganizationId));

		Organization otherOrganization = organizationRepository
				.save(new Organization("ORG-P2-" + suffix(), "Organisation tierce"));
		NotFoundException outOfPerimeter = assertThrows(NotFoundException.class,
				() -> scopeGuard.requireOrganization(user.getId(), otherOrganization.getId()));
		assertEquals(ErrorCode.NOT_FOUND, outOfPerimeter.errorCode());

		// Refus par défaut : un compte sans affectation n'a aucun périmètre.
		User withoutAssignment = userWithoutAssignment();
		assertThrows(NotFoundException.class,
				() -> scopeGuard.requireOrganization(withoutAssignment.getId(), withoutAssignment.getOrganization()
						.getId()));

		// Inconnu et hors périmètre : même détail (anti-énumération).
		NotFoundException unknown = assertThrows(NotFoundException.class,
				() -> scopeGuard.requireOrganization(user.getId(), UUID.randomUUID()));
		assertEquals(outOfPerimeter.getMessage(), unknown.getMessage());
	}

	@Test
	void projectPerimeterDistinguishesScopedAndOrgWideAssignments() {
		User scopedUser = userWithoutAssignment();
		Organization organization = scopedUser.getOrganization();
		ProjectRef first = projectRepository.save(new ProjectRef(organization, "P1-" + suffix(), "Projet 1"));
		ProjectRef second = projectRepository.save(new ProjectRef(organization, "P2-" + suffix(), "Projet 2"));
		assign(scopedUser, organization, first, null, null, null, null);

		// Affectation bornée à un projet : uniquement ce projet.
		assertDoesNotThrow(() -> scopeGuard.requireProject(scopedUser.getId(), first.getId()));
		assertThrows(NotFoundException.class, () -> scopeGuard.requireProject(scopedUser.getId(), second.getId()));

		// Affectation organisation large : les projets de l'organisation.
		User orgWideUser = userWithoutAssignment();
		assign(orgWideUser, organization, null, null, null, null, null);
		assertDoesNotThrow(() -> scopeGuard.requireProject(orgWideUser.getId(), first.getId()));
		assertDoesNotThrow(() -> scopeGuard.requireProject(orgWideUser.getId(), second.getId()));

		// Projet d'une autre organisation : hors périmètre.
		Organization otherOrganization = organizationRepository
				.save(new Organization("ORG-P3-" + suffix(), "Organisation tierce"));
		ProjectRef foreign = projectRepository.save(new ProjectRef(otherOrganization, "P3-" + suffix(), "Projet 3"));
		assertThrows(NotFoundException.class, () -> scopeGuard.requireProject(orgWideUser.getId(), foreign.getId()));

		// Projet inconnu : même 404.
		assertThrows(NotFoundException.class,
				() -> scopeGuard.requireProject(orgWideUser.getId(), UUID.randomUUID()));
	}

	@Test
	void zonePerimeterFollowsTheGeographicHierarchy() {
		Region firstRegion = regionRepository.save(new Region("R1" + suffix(), "Région 1"));
		Department firstDepartment = departmentRepository
				.save(new Department(firstRegion, "D1" + suffix(), "Département 1"));
		Commune firstCommune = communeRepository.save(new Commune(firstDepartment, "C1" + suffix(), "Commune 1"));
		Village firstVillage = villageRepository.save(new Village(firstCommune, "V1" + suffix(), "Village 1"));

		Region otherRegion = regionRepository.save(new Region("R2" + suffix(), "Région 2"));
		Department otherDepartment = departmentRepository
				.save(new Department(otherRegion, "D2" + suffix(), "Département 2"));
		Commune otherCommune = communeRepository.save(new Commune(otherDepartment, "C2" + suffix(), "Commune 2"));
		Village otherVillage = villageRepository.save(new Village(otherCommune, "V2" + suffix(), "Village 2"));

		// Affectation au niveau région : couvre tout le dessous, rien d'ailleurs.
		User regionUser = userWithoutAssignment();
		assign(regionUser, regionUser.getOrganization(), null, firstRegion, null, null, null);
		assertDoesNotThrow(() -> scopeGuard.requireZone(regionUser.getId(), ZoneScope.region(firstRegion.getId())));
		assertDoesNotThrow(
				() -> scopeGuard.requireZone(regionUser.getId(), ZoneScope.department(firstDepartment.getId())));
		assertDoesNotThrow(() -> scopeGuard.requireZone(regionUser.getId(), ZoneScope.commune(firstCommune.getId())));
		assertDoesNotThrow(() -> scopeGuard.requireZone(regionUser.getId(), ZoneScope.village(firstVillage.getId())));
		assertThrows(NotFoundException.class, () -> scopeGuard.requireZone(regionUser.getId(),
				ZoneScope.village(otherVillage.getId())));
		assertThrows(NotFoundException.class,
				() -> scopeGuard.requireZone(regionUser.getId(), ZoneScope.region(otherRegion.getId())));

		// Affectation commune : ses villages et elle-même, pas au-dessus ni ailleurs.
		User communeUser = userWithoutAssignment();
		assign(communeUser, communeUser.getOrganization(), null, null, null, firstCommune, null);
		assertDoesNotThrow(() -> scopeGuard.requireZone(communeUser.getId(), ZoneScope.commune(firstCommune.getId())));
		assertDoesNotThrow(() -> scopeGuard.requireZone(communeUser.getId(), ZoneScope.village(firstVillage.getId())));
		assertThrows(NotFoundException.class,
				() -> scopeGuard.requireZone(communeUser.getId(), ZoneScope.department(firstDepartment.getId())));
		assertThrows(NotFoundException.class,
				() -> scopeGuard.requireZone(communeUser.getId(), ZoneScope.commune(otherCommune.getId())));

		// Affectation village : ce village seulement.
		User villageUser = userWithoutAssignment();
		assign(villageUser, villageUser.getOrganization(), null, null, null, null, firstVillage);
		assertDoesNotThrow(() -> scopeGuard.requireZone(villageUser.getId(), ZoneScope.village(firstVillage.getId())));
		assertThrows(NotFoundException.class,
				() -> scopeGuard.requireZone(villageUser.getId(), ZoneScope.commune(firstCommune.getId())));

		// Zone inconnue : même 404.
		assertThrows(NotFoundException.class,
				() -> scopeGuard.requireZone(regionUser.getId(), ZoneScope.village(UUID.randomUUID())));
	}

	private User userWithoutAssignment() {
		return userRepository.findByEmail(support.newUser(true, false)).orElseThrow();
	}

	private void assign(User user, Organization organization, ProjectRef project, Region region, Department department,
			Commune commune, Village village) {
		Role role = roleRepository.findByCode("AGENT").orElseThrow();
		assignmentRepository.saveAndFlush(
				new UserRoleAssignment(user, role, organization, project, region, department, commune, village, null));
	}

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}
}
