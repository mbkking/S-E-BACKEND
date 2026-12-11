// Classe Java SchemaConstraintIntegrationTest du backend S&E.
package com.ong.se.persistence;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import com.ong.se.support.PostgresIntegrationTest;

class SchemaConstraintIntegrationTest extends PostgresIntegrationTest {

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void rejectsDuplicateEmail() {
		UUID organizationId = insertOrganization();
		String email = "dup-" + UUID.randomUUID() + "@example.org";
		insertUser(organizationId, email);

		assertThrows(DataIntegrityViolationException.class,
				() -> insertUser(organizationId, email));
	}

	@Test
	void rejectsNonLowercaseEmail() {
		UUID organizationId = insertOrganization();
		String email = "UPPER-" + UUID.randomUUID() + "@EXAMPLE.ORG";

		assertThrows(DataIntegrityViolationException.class,
				() -> insertUser(organizationId, email));
	}

	@Test
	void rejectsDuplicateAssignmentIncludingNullScopes() {
		UUID organizationId = insertOrganization();
		UUID userId = insertUser(organizationId, "assign-" + UUID.randomUUID() + "@example.org");
		UUID roleId = roleId("ADMIN");

		insertAssignment(userId, roleId, organizationId, null, null);

		assertThrows(DataIntegrityViolationException.class,
				() -> insertAssignment(userId, roleId, organizationId, null, null));
	}

	@Test
	void rejectsAssignmentWithMoreThanOneGeographicLevel() {
		UUID organizationId = insertOrganization();
		UUID userId = insertUser(organizationId, "zone-" + UUID.randomUUID() + "@example.org");
		UUID roleId = roleId("ADMIN");
		UUID regionId = insertRegion();
		UUID departmentId = insertDepartment(regionId);

		assertThrows(DataIntegrityViolationException.class,
				() -> insertAssignment(userId, roleId, organizationId, regionId, departmentId));
	}

	@Test
	void rejectsDuplicateRefreshTokenHash() {
		UUID organizationId = insertOrganization();
		UUID userId = insertUser(organizationId, "token-" + UUID.randomUUID() + "@example.org");
		UUID sessionId = insertSession(userId);
		String tokenHash = "a".repeat(64);

		insertRefreshToken(sessionId, userId, tokenHash);

		assertThrows(DataIntegrityViolationException.class,
				() -> insertRefreshToken(sessionId, userId, tokenHash));
	}

	@Test
	void rejectsUpdateAndDeleteOnAuditEvents() {
		UUID eventId = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO audit_events (id, actor_type, action, outcome)
				VALUES (?, 'SYSTEM', 'TEST_IMMUTABILITY', 'SUCCESS')
				""", eventId);

		assertThrows(DataIntegrityViolationException.class,
				() -> jdbcTemplate.update("UPDATE audit_events SET action = 'CHANGED' WHERE id = ?", eventId));
		assertThrows(DataIntegrityViolationException.class,
				() -> jdbcTemplate.update("DELETE FROM audit_events WHERE id = ?", eventId));
	}

	private UUID insertOrganization() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO organizations (id, code, name) VALUES (?, ?, ?)",
				id, "ORG-" + id, "Organisation " + id);
		return id;
	}

	private UUID insertUser(UUID organizationId, String email) {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO users (id, organization_id, email, first_name, last_name, password_hash)
				VALUES (?, ?, ?, 'Test', 'User', '$argon2id$placeholder')
				""", id, organizationId, email);
		return id;
	}

	private UUID roleId(String code) {
		return jdbcTemplate.queryForObject("SELECT id FROM roles WHERE code = ? LIMIT 1", UUID.class, code);
	}

	private UUID insertRegion() {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO regions (id, code, name) VALUES (?, ?, ?)",
				id, "REG-" + id, "Region " + id);
		return id;
	}

	private UUID insertDepartment(UUID regionId) {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("INSERT INTO departments (id, region_id, code, name) VALUES (?, ?, ?, ?)",
				id, regionId, "DEP-" + id, "Departement " + id);
		return id;
	}

	private void insertAssignment(UUID userId, UUID roleId, UUID organizationId,
			UUID regionId, UUID departmentId) {
		jdbcTemplate.update("""
				INSERT INTO user_role_assignments
				    (id, user_id, role_id, organization_id, region_id, department_id)
				VALUES (?, ?, ?, ?, ?, ?)
				""", UUID.randomUUID(), userId, roleId, organizationId, regionId, departmentId);
	}

	private UUID insertSession(UUID userId) {
		UUID id = UUID.randomUUID();
		jdbcTemplate.update("""
				INSERT INTO auth_sessions (id, user_id, expires_at)
				VALUES (?, ?, now() + interval '1 hour')
				""", id, userId);
		return id;
	}

	private void insertRefreshToken(UUID sessionId, UUID userId, String tokenHash) {
		jdbcTemplate.update("""
				INSERT INTO refresh_tokens
				    (id, session_id, user_id, token_hash, family_id, expires_at)
				VALUES (?, ?, ?, ?, ?, now() + interval '1 day')
				""", UUID.randomUUID(), sessionId, userId, tokenHash, UUID.randomUUID());
	}
}
