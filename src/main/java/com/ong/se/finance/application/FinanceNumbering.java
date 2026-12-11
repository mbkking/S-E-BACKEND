// Numeros des depenses et des bons de commande (M11, lot 2).
package com.ong.se.finance.application;

import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Compteur par organisation, nature et annee, incremente atomiquement par la base
 * ({@code insert ... on conflict do update}) : deux demandes simultanees ne prennent jamais
 * le meme numero.
 */
@Component
class FinanceNumbering {

	private final JdbcTemplate jdbc;

	FinanceNumbering(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	/** Ex. {@code next(org, "DEP", 2026)} -> "DEP-2026-0031". */
	String next(UUID organizationId, String prefix, int year) {
		Integer value = jdbc.queryForObject("""
				insert into fin_sequences (organization_id, name, year, next_value)
				values (?, ?, ?, 1)
				on conflict (organization_id, name, year) do update set next_value = fin_sequences.next_value + 1
				returning next_value
				""", Integer.class, organizationId, prefix, (short) year);
		return String.format("%s-%d-%04d", prefix, year, value);
	}
}
