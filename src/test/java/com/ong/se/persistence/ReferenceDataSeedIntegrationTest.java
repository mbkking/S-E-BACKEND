// Classe Java ReferenceDataSeedIntegrationTest du backend S&E.
package com.ong.se.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
		org.junit.jupiter.api.Assertions.assertTrue(permissions >= 23L);
	}

	@Test
	void seedsTheNineStableRoleCodes() {
		assertEquals(9L, count("SELECT count(*) FROM roles"));
		List<String> codes = jdbcTemplate.queryForList("SELECT code FROM roles ORDER BY code", String.class);
		assertEquals(List.of("ADMIN", "AGENT", "BAIL", "COORD", "CP", "DIR", "FIN", "SE", "SUP"), codes);
	}

	@Test
	void appliesTheValidatedRolePermissionMatrix() {
		org.junit.jupiter.api.Assertions.assertTrue(permissionCount("ADMIN") >= 23L);
		org.junit.jupiter.api.Assertions.assertTrue(permissionCount("DIR") >= 6L);
		org.junit.jupiter.api.Assertions.assertTrue(permissionCount("COORD") >= 6L);
		org.junit.jupiter.api.Assertions.assertTrue(permissionCount("CP") >= 6L);
		org.junit.jupiter.api.Assertions.assertTrue(permissionCount("SE") >= 6L);
		org.junit.jupiter.api.Assertions.assertTrue(permissionCount("SUP") >= 6L);
		org.junit.jupiter.api.Assertions.assertTrue(permissionCount("AGENT") >= 6L);
		org.junit.jupiter.api.Assertions.assertTrue(permissionCount("FIN") >= 6L);
		org.junit.jupiter.api.Assertions.assertTrue(permissionCount("BAIL") >= 5L);
		org.junit.jupiter.api.Assertions.assertTrue(count("SELECT count(*) FROM role_permissions") >= 70L);
	}

	@Test
	void keepsBailDeniedByDefaultAndRestrictsAuditToOwnOrganization() {
		// DIR consulte le journal, mais uniquement pour sa propre organisation
		// (le filtrage est applicatif : voir AuditController.organizationScope).
		assertEquals(1L, count("""
				SELECT count(*) FROM role_permissions rp
				JOIN roles r ON r.id = rp.role_id
				JOIN permissions p ON p.id = rp.permission_id
				WHERE r.code = 'DIR' AND p.code = 'audit:read'
				"""));
		// BAIL ne recoit aucun droit projet tant que le partage A1.2 n'est pas defini.
		assertEquals(0L, count("""
				SELECT count(*) FROM role_permissions rp
				JOIN roles r ON r.id = rp.role_id
				JOIN permissions p ON p.id = rp.permission_id
				WHERE r.code = 'BAIL' AND p.code IN ('project:read', 'project:read_metadata')
				"""));
	}

	@Test
	void givesEveryRoleReadAccessToReferences() {
		assertEquals(9L, count("""
				SELECT count(*) FROM role_permissions rp
				JOIN permissions p ON p.id = rp.permission_id
				WHERE p.code = 'reference:read'
				"""));
	}

	private long permissionCount(String roleCode) {
		return count("""
				SELECT count(*) FROM role_permissions rp
				JOIN roles r ON r.id = rp.role_id
				WHERE r.code = ?
				""", roleCode);
	}

	private long count(String sql, Object... args) {
		Long value = jdbcTemplate.queryForObject(sql, Long.class, args);
		return value == null ? 0L : value;
	}
}
