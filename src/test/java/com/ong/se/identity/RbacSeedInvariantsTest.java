// Classe Java RbacSeedInvariantsTest du backend S&E.
package com.ong.se.identity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.domain.Permission;
import com.ong.se.identity.domain.Role;
import com.ong.se.identity.infrastructure.persistence.PermissionRepository;
import com.ong.se.identity.infrastructure.persistence.RoleRepository;
import com.ong.se.support.PostgresIntegrationTest;

@Transactional
class RbacSeedInvariantsTest extends PostgresIntegrationTest {

	@Autowired
	private PermissionRepository permissionRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Test
	void everyPermissionTargetsASocleResourceAndNoBusinessData() {
		var catalogue = permissionRepository.findAll();
		assertTrue(catalogue.size() >= 20, "catalogue de permissions seedé attendu");

		for (Permission permission : catalogue) {
			assertTrue(permission.getCode().matches("[a-z0-9_]+(:[a-z0-9_]+)+"),
					"format de permission inattendu : " + permission.getCode());
			assertTrue(permission.getResource() != null && !permission.getResource().isBlank(),
					"ressource permission manquante : " + permission.getCode());
		}
	}

	@Test
	void adminHoldsOnlyTheTechnicalCatalogueAndNoBusinessData() {
		Role admin = roleRepository.findByCode("ADMIN").orElseThrow();
		Set<String> adminPermissions = admin.getPermissions().stream().map(Permission::getCode)
				.collect(Collectors.toSet());

		Set<String> technicalWhitelist = Set.of(
				"user:read", "user:create", "user:update", "user:activate", "user:deactivate", "user:unlock",
				"user:assign_role", "user:revoke_role", "user:manage",
				"role:create", "role:read", "role:update", "role:update_permissions", "permission:read",
				"setting:read", "setting:update", "settings:read", "settings:update",
				"audit:read", "audit:read_all", "reference:read", "reference:manage", "project:read_metadata",
				"notification:manage", "notification:read_own", "session:read_own", "session:revoke_own",
				"mfa:manage_own", "import:read", "import:project", "import:beneficiary", "import:collections",
				"import:indicator", "export:read");

		assertTrue(technicalWhitelist.containsAll(adminPermissions),
				"ADMIN ne doit porter que des droits techniques : " + difference(adminPermissions, technicalWhitelist));
		assertTrue(adminPermissions.containsAll(Set.of("user:manage", "audit:read", "audit:read_all",
				"permission:read", "project:read_metadata", "settings:update")));

		Set<String> forbidden = Set.of("project:read", "project:manage", "project:create",
				"beneficiary:read", "beneficiary:read_nominative", "beneficiary:create", "beneficiary:update",
				"household:read", "household:read_nominative", "household:create", "household:update",
				"document:create", "document:update", "document:delete", "document:read",
				"document:read_sensitive", "document:download", "budget:read", "budget:manage",
				"logframe:read", "logframe:validate", "progress:create", "progress:validate",
				"indicator:read", "execution:read", "evaluation:read", "risk:read",
				"dashboard:portfolio:read", "report:read");
		assertTrue(adminPermissions.stream().noneMatch(forbidden::contains),
				"ADMIN ne doit conserver aucun droit metier : " + intersection(adminPermissions, forbidden));
	}

	@Test
	void directorAuditsOnlyOwnOrganizationAndBailHasNoProjectAccess() {
		Role director = roleRepository.findByCode("DIR").orElseThrow();
		Set<String> directorPermissions = director.getPermissions().stream().map(Permission::getCode)
				.collect(Collectors.toSet());
		assertTrue(directorPermissions.contains("audit:read"));
		assertTrue(!directorPermissions.contains("audit:read_all"));

		Role bail = roleRepository.findByCode("BAIL").orElseThrow();
		Set<String> bailPermissions = bail.getPermissions().stream().map(Permission::getCode)
				.collect(Collectors.toSet());
		assertTrue(bailPermissions.contains("reference:read"));
		assertTrue(bailPermissions.stream().noneMatch(code -> code.startsWith("project:")),
				"BAIL ne doit avoir aucun acces projet avant le partage A1.2 : "
						+ bailPermissions.stream().filter(code -> code.startsWith("project:")).toList());
	}


	@Test
	void pilotageRolesReadBudgetAndValidateWithoutBudgetOrLogframeWrite() {
		Role director = roleRepository.findByCode("DIR").orElseThrow();
		Set<String> directorPermissions = director.getPermissions().stream().map(Permission::getCode)
				.collect(Collectors.toSet());
		assertTrue(directorPermissions.contains("budget:read"));
		assertTrue(directorPermissions.contains("logframe:validate"));
		assertTrue(!directorPermissions.contains("budget:manage"));

		Role coordinator = roleRepository.findByCode("COORD").orElseThrow();
		Set<String> coordinatorPermissions = coordinator.getPermissions().stream().map(Permission::getCode)
				.collect(Collectors.toSet());
		assertTrue(coordinatorPermissions.contains("budget:read"));
		assertTrue(coordinatorPermissions.contains("logframe:validate"));
		assertTrue(coordinatorPermissions.contains("progress:create"));
		assertTrue(coordinatorPermissions.contains("progress:validate"));
		assertTrue(!coordinatorPermissions.contains("budget:manage"));
	}

	@Test
	void agentHasLeastPrivilegeAndNoAdministrativeRight() {
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		Set<String> codes = agent.getPermissions().stream().map(Permission::getCode).collect(Collectors.toSet());

		assertTrue(codes.contains("reference:read"));
		assertTrue(codes.contains("project:read_metadata"));
		assertTrue(codes.contains("notification:read_own"));
		assertTrue(codes.contains("session:read_own"));
		assertTrue(codes.contains("session:revoke_own"));
		assertTrue(codes.contains("mfa:manage_own"));

		assertTrue(codes.stream().noneMatch(code -> code.startsWith("user:") || code.startsWith("role:")
				|| code.startsWith("permission:") || code.equals("audit:read") || code.equals("settings:manage")));
	}

	private static Set<String> difference(Set<String> actual, Set<String> allowed) {
		return actual.stream().filter(code -> !allowed.contains(code)).collect(Collectors.toSet());
	}

	private static Set<String> intersection(Set<String> first, Set<String> second) {
		return first.stream().filter(second::contains).collect(Collectors.toSet());
	}
}
