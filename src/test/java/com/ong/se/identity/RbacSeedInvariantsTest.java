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

/**
 * E5 — invariants de la matrice RBAC seedée (U-10, U-11, cadrage §3) :
 *
 * <ul>
 * <li><strong>ADMIN sans nominatif</strong> : le catalogue de permissions ne
 * contient que des ressources du socle — aucun droit métier/nominatif
 * (bénéficiaires, rapports…) n'existe, donc aucun n'est accordé
 * implicitement à l'ADMIN ;</li>
 * <li>l'ADMIN reçoit exactement le catalogue, rien de plus ;</li>
 * <li>l'AGENT reste au plus petit privilège (pas de droits
 * d'administration).</li>
 * </ul>
 */
@Transactional
class RbacSeedInvariantsTest extends PostgresIntegrationTest {

	/** Ressources du socle Module 0 (cadrage §3.2) — toute autre ressource échoue. */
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
		// Aucun droit d'administration ni de consultation technique.
		assertTrue(codes.stream().noneMatch(code -> code.startsWith("user:") || code.startsWith("role:")
				|| code.startsWith("permission:") || code.equals("audit:read")));
	}
}
