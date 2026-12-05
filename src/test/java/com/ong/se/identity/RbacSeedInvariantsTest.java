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
	void adminHoldsTheTechnicalCatalogueButNoNominativeOrDocumentRead() {
		Role admin = roleRepository.findByCode("ADMIN").orElseThrow();
		Set<String> catalogue = permissionRepository.findAll().stream().map(Permission::getCode)
				.collect(Collectors.toSet());
		Set<String> adminPermissions = admin.getPermissions().stream().map(Permission::getCode)
				.collect(Collectors.toSet());

		Set<String> withdrawnFromAdmin = Set.of("beneficiary:read", "beneficiary:read_nominative",
				"household:read", "household:read_nominative", "document:read", "document:read_sensitive",
				"document:download");
		Set<String> expected = catalogue.stream().filter(code -> !withdrawnFromAdmin.contains(code))
				.collect(Collectors.toSet());

		assertEquals(expected, adminPermissions);
		assertTrue(adminPermissions.containsAll(
				Set.of("user:manage", "audit:read", "permission:read", "project:manage")));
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
}
