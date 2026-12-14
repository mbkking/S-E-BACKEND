// Classe Java FlywayMigrationIntegrationTest du backend S&E.
package com.ong.se.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import com.ong.se.support.PostgresIntegrationTest;

class FlywayMigrationIntegrationTest extends PostgresIntegrationTest {

	@Autowired
	private Flyway flyway;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void appliesAllMigrationsUpToV106() {
		MigrationInfo current = flyway.info().current();
		assertNotNull(current);
		assertEquals("106", current.getVersion().getVersion());
		assertEquals(106, flyway.info().applied().length);
	}

	@Test
	void createsAllExpectedTables() {
		Integer count = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM information_schema.tables
				WHERE table_schema = 'public'
				  AND table_name IN (
				    'organizations', 'regions', 'departments', 'communes', 'villages',
				    'projects', 'users', 'roles', 'permissions', 'role_permissions',
				    'user_role_assignments', 'auth_sessions', 'refresh_tokens',
				    'password_reset_tokens', 'login_attempts', 'audit_events'
				  )
				""", Integer.class);
		assertEquals(16, count);
	}

	@Test
	void installsAuditImmutabilityTriggers() {
		Integer count = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM pg_trigger t
				JOIN pg_class c ON c.oid = t.tgrelid
				WHERE c.relname = 'audit_events'
				  AND NOT t.tgisinternal
				  AND t.tgname IN (
				    'trg_audit_events_no_update',
				    'trg_audit_events_no_delete',
				    'trg_audit_events_no_truncate'
				  )
				""", Integer.class);
		assertEquals(3, count);
	}

	@Test
	void installsBeneficiaryHistoryImmutabilityTriggers() {
		Integer count = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM pg_trigger t
				JOIN pg_class c ON c.oid = t.tgrelid
				WHERE c.relname = 'beneficiary_history'
				  AND NOT t.tgisinternal
				  AND t.tgname IN (
				    'trg_beneficiary_history_no_update',
				    'trg_beneficiary_history_no_delete'
				  )
				""", Integer.class);
		assertEquals(2, count);
	}

	@Test
	void installsRiskHistoryImmutabilityTriggers() {
		Integer count = jdbcTemplate.queryForObject("""
				SELECT count(*)
				FROM pg_trigger t
				JOIN pg_class c ON c.oid = t.tgrelid
				WHERE c.relname = 'risk_history'
				  AND NOT t.tgisinternal
				  AND t.tgname IN (
				    'trg_risk_history_no_update',
				    'trg_risk_history_no_delete'
				  )
				""", Integer.class);
		assertEquals(2, count);
	}
}
