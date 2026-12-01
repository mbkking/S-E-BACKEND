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

	private static final Set<String> SOCLE_RESOURCES = Set.of("user", "role", "permission", "reference", "project",
			"notification", "session", "mfa", "audit", "settings");

	@Autowired
	private PermissionRepository permissionRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Test
	void everyPermissionTargetsASocleResourceAndNoBusinessData() {
		var catalogue = permissionRepository.findAll();
		assertTrue(catalogue.size() >= 20, "catalogue de permissions seedé attendu");

		for (Permission permission : catalogue) {
			assertTrue(permission.getCode().matches("[a-z_]+:[a-z_]+"),
					"format de permission inattendu : " + permission.getCode());
			assertTrue(SOCLE_RESOURCES.contains(permission.getResource()),
					"permission hors périmètre du socle (risque d'accès métier nominatif implicite) : "
							+ permission.getCode() + " → ressource " + permission.getResource());
		}
	}

	@Test
	void adminHoldsExactlyTheCatalogueAndNothingMore() {
		Role admin = roleRepository.findByCode("ADMIN").orElseThrow();
		Set<String> catalogue = permissionRepository.findAll().stream().map(Permission::getCode)
				.collect(Collectors.toSet());
		Set<String> adminPermissions = admin.getPermissions().stream().map(Permission::getCode)
				.collect(Collectors.toSet());

		assertEquals(catalogue, adminPermissions);
	}

	@Test
	void agentHasLeastPrivilegeAndNoAdministrativeRight() {
		Role agent = roleRepository.findByCode("AGENT").orElseThrow();
		Set<String> codes = agent.getPermissions().stream().map(Permission::getCode).collect(Collectors.toSet());

		assertEquals(Set.of("reference:read", "project:read_metadata", "notification:read_own", "session:read_own",
				"session:revoke_own", "mfa:manage_own"), codes);

		assertTrue(codes.stream().noneMatch(code -> code.startsWith("user:") || code.startsWith("role:")
				|| code.startsWith("permission:") || code.equals("audit:read")));
	}
}
