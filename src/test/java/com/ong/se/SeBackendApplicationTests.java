// Classe Java SeBackendApplicationTests du backend S&E.
package com.ong.se;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.support.PostgresIntegrationTest;

@Transactional
class SeBackendApplicationTests extends PostgresIntegrationTest {

	@Autowired
	private Flyway flyway;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	@Test
	void migrationsAreAppliedAndSchemaIsValidated() {
		assertEquals("106", flyway.info().current().getVersion().getVersion());
		assertEquals(106, flyway.info().applied().length);
		Integer organizations = jdbcTemplate.queryForObject("select count(*) from organizations", Integer.class);
		assertTrue(organizations != null && organizations >= 0);
	}

	@Test
	void organizationCodeIsUnique() {
		UUID firstId = UUID.randomUUID();
		jdbcTemplate.update("insert into organizations (id, code, name) values (?, ?, ?)",
				firstId, "ONG-TEST", "Organisation de test");

		assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
				"insert into organizations (id, code, name) values (?, ?, ?)",
				UUID.randomUUID(), "ONG-TEST", "Doublon"));
	}

	@Test
	void organizationCodeMustNotBeBlank() {
		assertThrows(DataIntegrityViolationException.class, () -> jdbcTemplate.update(
				"insert into organizations (id, code, name) values (?, ?, ?)",
				UUID.randomUUID(), "   ", "Organisation"));
	}
}
