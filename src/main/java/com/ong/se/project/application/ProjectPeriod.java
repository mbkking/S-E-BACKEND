package com.ong.se.project.application;

import java.sql.Date;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import com.ong.se.common.error.ValidationException;

/**
 * Cohérence des dates d'un projet : une seule règle, appliquée à chaque saisie.
 *
 * <ul>
 * <li>Toute période (activité, jalon, cible, mesure, résultat, mesure d'atténuation…) commence
 * avant de finir et tient dans la période du projet.</li>
 * <li>Un fait constaté (mesure, avancement, intervention, paiement) n'est jamais daté dans le
 * futur.</li>
 * <li>Les dates du projet ne peuvent pas être resserrées si elles laissent dehors des données
 * déjà saisies : on corrige d'abord ces données.</li>
 * </ul>
 *
 * Un projet sans dates (brouillon) n'impose rien : la soumission exige ses dates.
 */
@Component
public class ProjectPeriod {

	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private final NamedParameterJdbcTemplate jdbc;

	public ProjectPeriod(JdbcTemplate jdbcTemplate) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
	}

	/** Période du projet ; bornes nulles si le projet n'est pas encore daté. */
	public record Period(LocalDate start, LocalDate end) {

		boolean contains(LocalDate date) {
			return (start == null || !date.isBefore(start)) && (end == null || !date.isAfter(end));
		}

		String label() {
			return "du " + format(start) + " au " + format(end);
		}
	}

	public Period of(UUID projectId) {
		if (projectId == null) {
			return new Period(null, null);
		}
		List<Period> rows = jdbc.query(
				"select start_date, end_date from projects where id = :id",
				new MapSqlParameterSource("id", projectId),
				(rs, i) -> new Period(toLocal(rs.getDate("start_date")), toLocal(rs.getDate("end_date"))));
		return rows.isEmpty() ? new Period(null, null) : rows.get(0);
	}

	// Contrôles d'une saisie -------------------------------------------------------------------

	/** Début avant fin, et période entière dans celle du projet. */
	public void requireRange(UUID projectId, LocalDate start, LocalDate end, String field, String what) {
		requireOrdered(start, end, field, what);
		Period project = of(projectId);
		if (start != null && !project.contains(start)) {
			throw outside(field, what + " commence le " + format(start), project);
		}
		if (end != null && !project.contains(end)) {
			throw outside(field, what + " finit le " + format(end), project);
		}
	}

	/** Une date ponctuelle (jalon, échéance) dans la période du projet. */
	public void requireDate(UUID projectId, LocalDate date, String field, String what) {
		if (date == null) {
			return;
		}
		Period project = of(projectId);
		if (!project.contains(date)) {
			throw outside(field, what + " est datée du " + format(date), project);
		}
	}

	/** Un fait constaté : dans la période du projet et jamais dans le futur. */
	public void requireObserved(UUID projectId, LocalDate date, String field, String what) {
		requireNotFuture(date, field, what);
		requireDate(projectId, date, field, what);
	}

	/**
	 * Rôle de la personne dans l'organisation (« Coordinateur ») : affiché quand l'équipe du
	 * projet ne précise pas de fonction, pour qu'on reconnaisse qui est qui.
	 */
	public String roleName(UUID userId) {
		return jdbc.query("""
				select string_agg(distinct r.name, ', ' order by r.name)
				from user_role_assignments a
				join roles r on r.id = a.role_id
				where a.user_id = :user
				""", new MapSqlParameterSource("user", userId), (rs, i) -> rs.getString(1))
				.stream().findFirst().orElse(null);
	}

	public static void requireOrdered(LocalDate start, LocalDate end, String field, String what) {
		if (start != null && end != null && end.isBefore(start)) {
			throw new ValidationException(field,
					what + " : la fin (" + format(end) + ") précède le début (" + format(start) + ").");
		}
	}

	public static void requireNotFuture(LocalDate date, String field, String what) {
		if (date != null && date.isAfter(LocalDate.now())) {
			throw new ValidationException(field,
					what + " est datée du " + format(date) + " : on ne déclare pas un fait à venir.");
		}
	}

	// Changement des dates du projet -----------------------------------------------------------

	/**
	 * Refuse de nouvelles dates de projet qui laisseraient des données hors période, en nommant
	 * ce qui dépasse pour qu'on sache quoi corriger.
	 */
	public void requireContainsExisting(UUID projectId, LocalDate start, LocalDate end) {
		if (projectId == null || (start == null && end == null)) {
			return;
		}
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("id", projectId)
				.addValue("start", start == null ? null : Date.valueOf(start))
				.addValue("end", end == null ? null : Date.valueOf(end));

		List<String> problems = new ArrayList<>();
		add(problems, params, "activité(s)",
				"select count(*) from project_activities where project_id = :id and status <> 'ANNULEE' and "
						+ outside("start_date", "end_date"));
		add(problems, params, "jalon(s) du calendrier",
				"select count(*) from project_calendar_items where project_id = :id and "
						+ outside("start_date", "end_date"));
		add(problems, params, "cible(s) d'indicateur",
				"select count(*) from indicator_targets t join indicators i on i.id = t.indicator_id "
						+ "where i.project_id = :id and " + outside("t.period_start", "t.period_end"));
		add(problems, params, "mesure(s) d'indicateur",
				"select count(*) from indicator_realisations r join indicators i on i.id = r.indicator_id "
						+ "where i.project_id = :id and r.status <> 'REJECTED' and "
						+ outside("r.period_start", "r.period_end"));
		add(problems, params, "déclaration(s) d'avancement",
				"select count(*) from activity_progress where project_id = :id and status <> 'REJECTED' and "
						+ outside("reported_at", "reported_at"));
		add(problems, params, "intervention(s) auprès de bénéficiaires",
				"select count(*) from interventions where project_id = :id and status <> 'REJECTED' and "
						+ outside("occurred_at", "occurred_at"));

		if (!problems.isEmpty()) {
			Period wanted = new Period(start, end);
			throw new ValidationException("startDate", "Nouvelle période " + wanted.label() + " impossible : "
					+ String.join(", ", problems) + " en sortiraient. Corrigez d'abord leurs dates.");
		}
	}

	// Interne ----------------------------------------------------------------------------------

	private void add(List<String> problems, MapSqlParameterSource params, String what, String sql) {
		Long count = jdbc.queryForObject(sql, params, Long.class);
		if (count != null && count > 0) {
			problems.add(count + " " + what);
		}
	}

	/** Condition SQL : la période [startColumn, endColumn] déborde de [:start, :end]. */
	private static String outside(String startColumn, String endColumn) {
		return "((cast(:start as date) is not null and coalesce(" + startColumn + ", " + endColumn
				+ ") < cast(:start as date)) or (cast(:end as date) is not null and coalesce(" + endColumn + ", "
				+ startColumn + ") > cast(:end as date)))";
	}

	private static ValidationException outside(String field, String fact, Period project) {
		return new ValidationException(field, fact + ", hors de la période du projet (" + project.label() + ").");
	}

	private static String format(LocalDate date) {
		return date == null ? "—" : date.format(DAY);
	}

	private static LocalDate toLocal(Date date) {
		return date == null ? null : date.toLocalDate();
	}
}
