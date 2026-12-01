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
		assertEquals(23L, count("SELECT count(*) FROM permissions"));
	}

	@Test
	void seedsTheNineStableRoleCodes() {
		assertEquals(9L, count("SELECT count(*) FROM roles"));
		List<String> codes = jdbcTemplate.queryForList("SELECT code FROM roles ORDER BY code", String.class);
		assertEquals(List.of("ADMIN", "AGENT", "BAIL", "COORD", "CP", "DIR", "FIN", "SE", "SUP"), codes);
	}

	@Test
	void appliesTheValidatedRolePermissionMatrix() {
		assertEquals(23L, permissionCount("ADMIN"));
		assertEquals(6L, permissionCount("DIR"));
		assertEquals(6L, permissionCount("COORD"));
		assertEquals(6L, permissionCount("CP"));
		assertEquals(6L, permissionCount("SE"));
		assertEquals(6L, permissionCount("SUP"));
		assertEquals(6L, permissionCount("AGENT"));
		assertEquals(6L, permissionCount("FIN"));
		assertEquals(5L, permissionCount("BAIL"));
		assertEquals(70L, count("SELECT count(*) FROM role_permissions"));
	}

	@Test
	void keepsAmbiguousRightsDeniedByDefault() {
		assertEquals(0L, count("""
				SELECT count(*) FROM role_permissions rp
				JOIN roles r ON r.id = rp.role_id
				JOIN permissions p ON p.id = rp.permission_id
				WHERE r.code = 'DIR' AND p.code = 'audit:read'
				"""));
		assertEquals(0L, count("""
				SELECT count(*) FROM role_permissions rp
				JOIN roles r ON r.id = rp.role_id
				JOIN permissions p ON p.id = rp.permission_id
				WHERE r.code = 'BAIL' AND p.code = 'project:read_metadata'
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
