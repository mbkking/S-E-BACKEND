// Lecture des liens resultats de cadre logique (M2) depuis le module M3.
package com.ong.se.indicator.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IndicatorResultLinkRepository {

	private final JdbcTemplate jdbcTemplate;

	public IndicatorResultLinkRepository(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public List<UUID> findResultIds(UUID indicatorId) {
		return jdbcTemplate.queryForList(
				"SELECT result_id FROM logframe_result_indicators WHERE indicator_id = ? ORDER BY result_id",
				UUID.class, indicatorId);
	}
}
