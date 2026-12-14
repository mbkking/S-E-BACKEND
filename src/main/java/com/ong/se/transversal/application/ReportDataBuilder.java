// Construction du contenu des rapports generes (M6), dans le perimetre du demandeur.
package com.ong.se.transversal.application;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import com.ong.se.common.security.ScopeGuard;
import com.ong.se.transversal.domain.ReportJob;

/**
 * Produit les lignes d'un rapport (B46, B47).
 *
 * <ul>
 * <li>Perimetre : le projet du rapport, sinon les projets non supprimes de
 * l'organisation, restreints aux projets du demandeur s'il n'a pas une portee
 * organisation. Aucune ligne d'une autre organisation.</li>
 * <li>Periode : appliquee a la date propre de chaque type (periode de mesure,
 * dates prevues, identification du risque...).</li>
 * <li>Aucune donnee nominative : un rapport est stocke puis partage, il ne doit
 * pas devenir une extraction de personnes. Le rapport BENEFICIARIES est un
 * decompte ; les listes nominatives passent par les exports M8, soumis a
 * {@code beneficiary:read_nominative}.</li>
 * <li>Colonnes lisibles : codes et libelles plutot qu'identifiants techniques.</li>
 * </ul>
 *
 * Toutes les requetes sont parametrees.
 */
@Component
public class ReportDataBuilder {

	/** Plafond de lignes par rapport, comme avant la reecriture. */
	private static final int MAX_ROWS = 1000;

	private final NamedParameterJdbcTemplate jdbc;
	private final ScopeGuard scopeGuard;

	public ReportDataBuilder(JdbcTemplate jdbcTemplate, ScopeGuard scopeGuard) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
		this.scopeGuard = scopeGuard;
	}

	/** Colonnes (libelles) et lignes d'un rapport, dans l'ordre des colonnes. */
	public record ReportData(String type, List<String> columns, List<Map<String, Object>> rows) {
	}

	public ReportData build(ReportJob job) {
		String type = job.getReportType() == null ? "PROJECT" : job.getReportType().toUpperCase(Locale.ROOT);
		List<UUID> projectIds = projectsInScope(job);

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("projectIds", projectIds)
				.addValue("from", job.getPeriodStart())
				.addValue("to", job.getPeriodEnd())
				.addValue("limit", MAX_ROWS);

		if (projectIds.isEmpty()) {
			return new ReportData(type, columnsOf(type), List.of());
		}

		return switch (type) {
			case "PROJECT", "PROJECTS" -> query(type, PROJECTS, params);
			case "INDICATORS" -> query(type, INDICATORS, params);
			case "REALISATIONS" -> query(type, REALISATIONS, params);
			case "ACTIVITIES" -> query(type, ACTIVITIES, params);
			case "RISKS" -> query(type, RISKS, params);
			case "EVALUATIONS" -> query(type, EVALUATIONS, params);
			case "BENEFICIARIES" -> query(type, BENEFICIARIES, params);
			default -> new ReportData(type, List.of("Rapport", "État"),
					List.of(row("Rapport", type, "État", "Type de rapport non pris en charge")));
		};
	}

	// -------------------------------------------------------------------------
	// Perimetre
	// -------------------------------------------------------------------------

	private List<UUID> projectsInScope(ReportJob job) {
		if (job.getProject() != null) {
			return List.of(job.getProject().getId());
		}
		if (job.getOrganization() == null || job.getRequestedBy() == null) {
			return List.of();
		}

		List<UUID> organizationProjects = jdbc.queryForList(
				"select id from projects where organization_id = :organizationId and deleted_at is null",
				new MapSqlParameterSource("organizationId", job.getOrganization().getId()), UUID.class);

		Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(job.getRequestedBy().getId());
		return restriction
				.map(allowed -> organizationProjects.stream().filter(allowed::contains).toList())
				.orElse(organizationProjects);
	}

	// -------------------------------------------------------------------------
	// Requetes : chaque alias est le libelle de colonne du rapport
	// -------------------------------------------------------------------------

	private record ReportQuery(List<String> columns, String sql) {
	}

	private static final ReportQuery PROJECTS = new ReportQuery(
			List.of("Code", "Projet", "Statut", "Début", "Fin", "Budget", "Devise"),
			"""
					select p.code as "Code", p.name as "Projet", p.status as "Statut",
					       p.start_date as "Début", p.end_date as "Fin",
					       p.budget_amount as "Budget", p.currency as "Devise"
					from projects p
					where p.id in (:projectIds)
					  and (cast(:to as date) is null or p.start_date is null or p.start_date <= :to)
					  and (cast(:from as date) is null or p.end_date is null or p.end_date >= :from)
					order by p.code
					limit :limit
					""");

	private static final ReportQuery INDICATORS = new ReportQuery(
			List.of("Projet", "Code", "Indicateur", "Niveau", "Type", "Unité", "Référence", "Sens", "Statut"),
			"""
					select p.code as "Projet", i.code as "Code", i.title as "Indicateur", i.level as "Niveau",
					       i.indicator_type as "Type", i.unit as "Unité", i.baseline as "Référence",
					       i.direction as "Sens", i.status as "Statut"
					from indicators i
					join projects p on p.id = i.project_id
					where i.project_id in (:projectIds)
					order by p.code, i.code
					limit :limit
					""");

	private static final ReportQuery REALISATIONS = new ReportQuery(
			List.of("Projet", "Indicateur", "Début de période", "Fin de période", "Valeur", "Observation",
					"Ventilation", "Zone", "Statut"),
			"""
					select p.code as "Projet", i.code as "Indicateur",
					       r.period_start as "Début de période", r.period_end as "Fin de période",
					       r.value as "Valeur", r.text_value as "Observation",
					       r.disaggregation_value as "Ventilation", r.zone_label as "Zone", r.status as "Statut"
					from indicator_realisations r
					join indicators i on i.id = r.indicator_id
					join projects p on p.id = i.project_id
					where i.project_id in (:projectIds)
					  and i.data_source = 'MANUAL'
					  and (cast(:from as date) is null or r.period_end is null or r.period_end >= :from)
					  and (cast(:to as date) is null or r.period_start is null or r.period_start <= :to)
					order by p.code, i.code, r.period_start
					limit :limit
					""");

	private static final ReportQuery ACTIVITIES = new ReportQuery(
			List.of("Projet", "Code", "Activité", "Statut", "Début prévu", "Fin prévue", "Quantité prévue",
					"Unite", "Bloquee"),
			"""
					select p.code as "Projet", a.code as "Code", a.name as "Activité", a.status as "Statut",
					       a.start_date as "Début prévu", a.end_date as "Fin prévue",
					       a.quantity as "Quantité prévue", a.unit as "Unité",
					       case when a.blocked then 'oui' else 'non' end as "Bloquée"
					from project_activities a
					join projects p on p.id = a.project_id
					where a.project_id in (:projectIds)
					  and (cast(:to as date) is null or a.start_date is null or a.start_date <= :to)
					  and (cast(:from as date) is null or a.end_date is null or a.end_date >= :from)
					order by p.code, a.start_date nulls last, a.code
					limit :limit
					""");

	private static final ReportQuery RISKS = new ReportQuery(
			List.of("Projet", "Code", "Risque", "Catégorie", "Probabilité", "Impact", "Criticité", "Statut",
					"Identifie le"),
			"""
					select p.code as "Projet", k.code as "Code", k.title as "Risque", k.category as "Catégorie",
					       k.probability as "Probabilité", k.impact as "Impact", k.criticality as "Criticité",
					       k.status as "Statut", k.identified_at as "Identifié le"
					from risks k
					join projects p on p.id = k.project_id
					where k.project_id in (:projectIds)
					  and (cast(:to as date) is null or k.identified_at is null or k.identified_at <= :to)
					order by k.criticality desc nulls last, p.code, k.code
					limit :limit
					""");

	private static final ReportQuery EVALUATIONS = new ReportQuery(
			List.of("Projet", "Évaluation", "Type", "Statut", "Début prévu", "Fin prévue"),
			"""
					select p.code as "Projet", e.title as "Évaluation", e.type as "Type", e.status as "Statut",
					       e.planned_start as "Début prévu", e.planned_end as "Fin prévue"
					from evaluations e
					join projects p on p.id = e.project_id
					where e.project_id in (:projectIds)
					  and (cast(:to as date) is null or e.planned_start is null or e.planned_start <= :to)
					  and (cast(:from as date) is null or e.planned_end is null or e.planned_end >= :from)
					order by p.code, e.planned_start nulls last
					limit :limit
					""");

	/** Decompte de beneficiaires uniques par projet, sexe et vulnerabilite : aucun nom. */
	private static final ReportQuery BENEFICIARIES = new ReportQuery(
			List.of("Projet", "Sexe", "Vulnérabilité", "Bénéficiaires"),
			"""
					select p.code as "Projet", coalesce(b.gender, 'non renseigné') as "Sexe",
					       coalesce(b.vulnerability_category, 'non renseignée') as "Vulnérabilité",
					       count(distinct b.id) as "Bénéficiaires"
					from beneficiary_projects bp
					join beneficiaries b on b.id = bp.beneficiary_id and b.merged_into_id is null
					join projects p on p.id = bp.project_id
					where bp.project_id in (:projectIds)
					  and (cast(:to as date) is null or bp.registered_at is null or cast(bp.registered_at as date) <= :to)
					group by p.code, b.gender, b.vulnerability_category
					order by p.code, 2, 3
					limit :limit
					""");

	private ReportData query(String type, ReportQuery query, MapSqlParameterSource params) {
		List<Map<String, Object>> rows = new ArrayList<>(jdbc.queryForList(query.sql(), params));
		return new ReportData(type, query.columns(), rows);
	}

	private static List<String> columnsOf(String type) {
		return switch (type) {
			case "PROJECT", "PROJECTS" -> PROJECTS.columns();
			case "INDICATORS" -> INDICATORS.columns();
			case "REALISATIONS" -> REALISATIONS.columns();
			case "ACTIVITIES" -> ACTIVITIES.columns();
			case "RISKS" -> RISKS.columns();
			case "EVALUATIONS" -> EVALUATIONS.columns();
			case "BENEFICIARIES" -> BENEFICIARIES.columns();
			default -> List.of("Rapport", "État");
		};
	}

	private static Map<String, Object> row(Object... keyValues) {
		Map<String, Object> row = new LinkedHashMap<>();
		for (int i = 0; i + 1 < keyValues.length; i += 2) {
			row.put(String.valueOf(keyValues[i]), keyValues[i + 1]);
		}
		return row;
	}

	/** Periode lisible pour l'en-tete d'un rapport. */
	public static String periodLabel(LocalDate from, LocalDate to) {
		if (from == null && to == null) {
			return "toute la période";
		}
		return (from == null ? "..." : from.toString()) + " au " + (to == null ? "..." : to.toString());
	}
}
