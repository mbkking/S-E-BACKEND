package com.ong.se.indicator.application;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import com.ong.se.indicator.domain.Indicator;

/**
 * Valeur réalisée d'un indicateur calculé par le système, à partir des données déjà validées :
 * la fiche, la synthèse et les tableaux de bord lisent tous ce même calcul.
 *
 * <ul>
 * <li>BENEFICIARIES : personnes distinctes ayant reçu une intervention validée du projet,
 * éventuellement limitée à une activité et à un type d'intervention. Une personne servie deux
 * fois compte une fois.</li>
 * <li>ACTIVITY_PROGRESS : quantité validée de l'activité, selon la règle de l'exécution (une
 * version corrective validée remplace la déclaration d'origine).</li>
 * </ul>
 */
@Component
public class IndicatorSourceCalculator {

	/** Valeur calculée et nombre d'enregistrements validés qui la fondent. */
	public record Computed(BigDecimal value, long records) {
	}

	private final NamedParameterJdbcTemplate jdbc;

	public IndicatorSourceCalculator(JdbcTemplate jdbcTemplate) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
	}

	/** Bornes nulles : toute la vie du projet. */
	public Computed compute(Indicator indicator, LocalDate from, LocalDate to) {
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("project", indicator.getProject().getId())
				.addValue("activity", indicator.getSourceActivityId())
				.addValue("type", indicator.getSourceInterventionType())
				.addValue("from", from == null ? null : Date.valueOf(from))
				.addValue("to", to == null ? null : Date.valueOf(to));

		return switch (indicator.getDataSource()) {
			case "BENEFICIARIES" -> beneficiaries(params);
			case "ACTIVITY_PROGRESS" -> progress(params);
			default -> new Computed(BigDecimal.ZERO, 0);
		};
	}

	private Computed beneficiaries(MapSqlParameterSource params) {
		return jdbc.queryForObject("""
				select count(distinct i.beneficiary_id) as value, count(*) as records
				from interventions i
				where i.project_id = :project
				  and i.status = 'VALIDATED'
				  and i.beneficiary_id is not null
				  and (cast(:activity as uuid) is null or i.activity_id = cast(:activity as uuid))
				  and (cast(:type as varchar) is null or lower(i.type) = lower(cast(:type as varchar)))
				  and (cast(:from as date) is null or i.occurred_at >= cast(:from as date))
				  and (cast(:to as date) is null or i.occurred_at <= cast(:to as date))
				""", params, (rs, i) -> new Computed(BigDecimal.valueOf(rs.getLong("value")), rs.getLong("records")));
	}

	private Computed progress(MapSqlParameterSource params) {
		return jdbc.queryForObject("""
				select coalesce(sum(p.quantity_completed), 0) as value, count(*) as records
				from activity_progress p
				where p.activity_id = cast(:activity as uuid)
				  and p.status = 'VALIDATED'
				  and not exists (
				      select 1 from activity_progress c
				      where c.corrective_of_progress_id = p.id and c.status = 'VALIDATED')
				  and (cast(:from as date) is null or p.reported_at >= cast(:from as date))
				  and (cast(:to as date) is null or p.reported_at <= cast(:to as date))
				""", params, (rs, i) -> new Computed(rs.getBigDecimal("value"), rs.getLong("records")));
	}

	/** Activité d'un projet : son projet, son nom et son unité. */
	public record ActivityInfo(java.util.UUID projectId, String name, String unit) {
	}

	public java.util.Optional<ActivityInfo> activity(java.util.UUID activityId) {
		if (activityId == null) {
			return java.util.Optional.empty();
		}
		return jdbc.query("select project_id, name, unit from project_activities where id = :id",
				new MapSqlParameterSource("id", activityId),
				(rs, i) -> new ActivityInfo(rs.getObject("project_id", java.util.UUID.class), rs.getString("name"),
						rs.getString("unit")))
				.stream().findFirst();
	}

	/** Ce que l'on affiche pour expliquer d'où vient le chiffre. */
	public static String describe(String dataSource) {
		return switch (dataSource == null ? "MANUAL" : dataSource) {
			case "BENEFICIARIES" -> "bénéficiaires servis (registre)";
			case "ACTIVITY_PROGRESS" -> "avancement validé de l'activité";
			default -> "mesures saisies";
		};
	}
}
