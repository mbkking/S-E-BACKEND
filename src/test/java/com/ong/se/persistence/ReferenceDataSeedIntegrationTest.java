// Classe Java ReferenceDataSeedIntegrationTest du backend S&E.
package com.ong.se.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.ong.se.support.PostgresIntegrationTest;

class ReferenceDataSeedIntegrationTest extends PostgresIntegrationTest {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void seedsTheFullSoclePermissionCatalogue() {
		long permissions = count("SELECT count(*) FROM permissions");
		assertTrue(permissions >= 23L);
	}

	@Test
	void seedsTheNineStableRoleCodesPerOrganization() {
		List<String> orgIds = jdbcTemplate.queryForList(
				"SELECT DISTINCT r.organization_id::text FROM roles r JOIN organizations o ON o.id = r.organization_id WHERE r.organization_id IS NOT NULL AND o.code <> 'BINOV_PLATFORM'", String.class);
		if (orgIds.isEmpty()) {
			List<String> codes = jdbcTemplate.queryForList(
					"SELECT code FROM roles WHERE organization_id IS NULL ORDER BY code", String.class);
			assertEquals(List.of("ADMIN", "AGENT", "BAIL", "COORD", "CP", "DIR", "FIN", "SE", "SUP"), codes);
		}
		else {
			for (String orgId : orgIds) {
				List<String> codes = jdbcTemplate.queryForList(
						"SELECT code FROM roles WHERE organization_id = ?::uuid ORDER BY code", String.class, orgId);
				assertEquals(List.of("ADMIN", "AGENT", "BAIL", "COORD", "CP", "DIR", "FIN", "SE", "SUP"), codes,
						"les 9 roles standard doivent exister pour l'organisation " + orgId);
			}
			// note: des roles globaux (organization_id null) peuvent subsister dans un conteneur partage
			// lorsque la migration V76 a tourne avant la creation des organisations de test.
		}
	}

	@Test
	void appliesTheValidatedRolePermissionMatrix() {
		String where = orgScopeWhere();
		Object[] args = orgScopeArgs();
		assertTrue(permissionCount(where, args, "ADMIN") >= 23L);
		assertTrue(permissionCount(where, args, "DIR") >= 6L);
		assertTrue(permissionCount(where, args, "COORD") >= 6L);
		assertTrue(permissionCount(where, args, "CP") >= 6L);
		assertTrue(permissionCount(where, args, "SE") >= 6L);
		assertTrue(permissionCount(where, args, "SUP") >= 6L);
		assertTrue(permissionCount(where, args, "AGENT") >= 6L);
		assertTrue(permissionCount(where, args, "FIN") >= 6L);
		assertTrue(permissionCount(where, args, "BAIL") >= 5L);
	}

	@Test
	void keepsBailDeniedByDefaultAndRestrictsAuditToOwnOrganization() {
		String where = orgScopeWhere();
		Object[] args = orgScopeArgs();
		assertEquals(1L, count("SELECT count(*) FROM role_permissions rp "
				+ "JOIN roles r ON r.id = rp.role_id "
				+ "JOIN permissions p ON p.id = rp.permission_id "
				+ "WHERE r.code = 'DIR' AND p.code = 'audit:read' AND " + where, args));
		assertEquals(0L, count("SELECT count(*) FROM role_permissions rp "
				+ "JOIN roles r ON r.id = rp.role_id "
				+ "JOIN permissions p ON p.id = rp.permission_id "
				+ "WHERE r.code = 'BAIL' AND p.code IN ('project:read', 'project:read_metadata') AND " + where, args));
	}

	@Test
	void givesEveryRoleReadAccessToReferences() {
		String where = orgScopeWhere();
		Object[] args = orgScopeArgs();
		assertEquals(9L, count("SELECT count(*) FROM role_permissions rp "
				+ "JOIN roles r ON r.id = rp.role_id "
				+ "JOIN permissions p ON p.id = rp.permission_id "
				+ "WHERE p.code = 'reference:read' AND " + where, args));
	}

	private String orgScopeWhere() {
		String orgId = anyOrgId();
		return orgId == null ? "r.organization_id IS NULL" : "r.organization_id = ?::uuid";
	}

	private Object[] orgScopeArgs() {
		String orgId = anyOrgId();
		return orgId == null ? new Object[0] : new Object[] { orgId };
	}

	private String anyOrgId() {
		List<String> ids = jdbcTemplate.queryForList(
				"SELECT r.organization_id::text FROM roles r JOIN organizations o ON o.id = r.organization_id WHERE r.organization_id IS NOT NULL AND o.code <> 'BINOV_PLATFORM' LIMIT 1", String.class);
		return ids.isEmpty() ? null : ids.get(0);
	}

	private long permissionCount(String where, Object[] orgArgs, String roleCode) {
		Object[] args = new Object[orgArgs.length + 1];
		args[0] = roleCode;
		System.arraycopy(orgArgs, 0, args, 1, orgArgs.length);
		return count("SELECT count(*) FROM role_permissions rp JOIN roles r ON r.id = rp.role_id WHERE r.code = ? AND "
				+ where, args);
	}

	private long count(String sql, Object... args) {
		Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
		return value == null ? 0L : value;
	}
}
