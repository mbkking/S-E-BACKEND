// Repository d'agregation M6 : requetes SQL agregees evitant les N+1.
package com.ong.se.dashboard.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Agrégats M6 calculés directement en base. Toutes les méthodes acceptent un
 * périmètre de projets déjà résolu par l'application : aucun filtre de sécurité
 * n'est délégué à cette classe.
 */
@Repository
public class DashboardQueryRepository {

	private final NamedParameterJdbcTemplate jdbc;

	public DashboardQueryRepository(NamedParameterJdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	// ------------------------------------------------------------------
	// Projets et budget
	// ------------------------------------------------------------------

	public List<ProjectStatusCount> projectStatusCounts(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		String sql = "select status, count(*) as cnt from projects where id in (:ids) group by status";
		return jdbc.query(sql, ids(projectIds),
				(rs, i) -> new ProjectStatusCount(rs.getString("status"), rs.getLong("cnt")));
	}

	public List<ProjectBudgetRow> projectBudgets(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		String sql = """
				select coalesce(currency, 'N/A') as currency,
				       coalesce(sum(budget_amount), 0) as planned
				from projects
				where id in (:ids)
				group by coalesce(currency, 'N/A')
				""";
		return jdbc.query(sql, ids(projectIds),
				(rs, i) -> new ProjectBudgetRow(rs.getString("currency"), rs.getBigDecimal("planned")));
	}

	public List<BudgetLineRow> budgetLines(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		String sql = """
				-- Engage et paye lus dans les depenses M11 ; repli sur budget_lines legacy.
				select coalesce(b.currency, 'N/A') as currency,
				       count(*) as line_count,
				       coalesce(sum(b.planned_amount), 0) as planned,
				       coalesce(sum(case when (x.committed_m11 + x.paid_m11) > 0 then (x.committed_m11 + x.paid_m11) else coalesce(b.committed_amount, 0) end), 0) as committed,
				       coalesce(sum(case when x.paid_m11 > 0 then x.paid_m11 else coalesce(b.actual_amount, 0) end), 0) as actual
				from budget_lines b
				cross join lateral (
				    select
				        coalesce((select sum(coalesce(e.amount, e.estimated_amount)) from fin_expenses e
				                  where e.budget_line_id = b.id
				                    and ((e.kind = 'PURCHASE_ORDER' and e.status in ('COMMITTED', 'ENDORSED', 'VALIDATED', 'DELIVERED'))
				                      or (e.kind = 'PETTY' and e.status = 'VALIDATED')
				                      or (e.kind = 'ADVANCE' and e.status in ('VALIDATED', 'DISBURSED', 'JUSTIFIED')))), 0) as committed_m11,
				        coalesce((select sum(l.debit - l.credit) from fin_journal_lines l
				                  join fin_journal_entries je on je.id = l.entry_id
				                  join fin_accounts a on a.id = l.account_id
				                  where l.budget_line_id = b.id and je.status = 'POSTED'
				                    and a.account_class in (2, 6)), 0) as paid_m11
				) x
				where b.project_id in (:ids)
				group by coalesce(b.currency, 'N/A')
				""";
		return jdbc.query(sql, ids(projectIds), (rs, i) -> new BudgetLineRow(rs.getString("currency"),
				rs.getLong("line_count"), rs.getBigDecimal("planned"), rs.getBigDecimal("committed"),
				rs.getBigDecimal("actual")));
	}

	public List<ProjectActivityRow> projectActivityRows(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		String sql = """
				select project_id,
				       count(*) as total,
				       count(*) filter (where status = 'ACHEVEE') as completed,
				       count(*) filter (where status = 'EN_COURS') as in_progress,
				       count(*) filter (where status = 'EN_RETARD') as delayed,
				       count(*) filter (where blocked = true) as blocked,
				       count(*) filter (where end_date < current_date and status not in ('ACHEVEE','ANNULEE')) as overdue
				from project_activities
				where project_id in (:ids)
				group by project_id
				""";
		return jdbc.query(sql, ids(projectIds), (rs, i) -> new ProjectActivityRow(rs.getObject("project_id", UUID.class),
				rs.getLong("total"), rs.getLong("completed"), rs.getLong("in_progress"), rs.getLong("delayed"),
				rs.getLong("blocked"), rs.getLong("overdue")));
	}

	// ------------------------------------------------------------------
	// Activités et exécution M5
	// ------------------------------------------------------------------

	public ActivityTotals activityTotals(Collection<UUID> projectIds, LocalDate from, LocalDate to) {
		if (isEmpty(projectIds)) {
			return ActivityTotals.empty();
		}
		MapSqlParameterSource params = ids(projectIds);
		StringBuilder where = new StringBuilder(" where project_id in (:ids)");
		appendActivityPeriod(where, params, from, to);
		String baseSql = """
				select count(*) as total,
				       count(*) filter (where status = 'ACHEVEE') as completed,
				       count(*) filter (where status = 'EN_COURS') as in_progress,
				       count(*) filter (where status = 'EN_RETARD') as delayed,
				       count(*) filter (where status in ('PLANIFIEE','AFFECTEE')) as planned,
				       count(*) filter (where blocked = true) as blocked,
				       count(*) filter (where end_date < current_date and status not in ('ACHEVEE','ANNULEE')) as overdue,
				       coalesce(sum(quantity), 0) as planned_quantity
				from project_activities
				""" + where;
		ActivityTotals base = jdbc.queryForObject(baseSql, params, (rs, i) -> new ActivityTotals(rs.getLong("total"),
				rs.getLong("completed"), rs.getLong("in_progress"), rs.getLong("delayed"), rs.getLong("planned"),
				rs.getLong("blocked"), rs.getLong("overdue"), rs.getBigDecimal("planned_quantity"),
				BigDecimal.ZERO, null));

		MapSqlParameterSource completedParams = ids(projectIds);
		StringBuilder completedWhere = new StringBuilder(
				" where ap.project_id in (:ids) and ap.status = 'VALIDATED'");
		appendProgressPeriod(completedWhere, completedParams, from, to);
		BigDecimal completedQuantity = jdbc.queryForObject(
				"select coalesce(sum(ap.quantity_completed), 0) from activity_progress ap" + completedWhere,
				completedParams, BigDecimal.class);

		BigDecimal rate = weightedExecutionRate(projectIds, from, to);
		return new ActivityTotals(base.total(), base.completed(), base.inProgress(), base.delayed(), base.planned(),
				base.blocked(), base.overdue(), base.plannedQuantity(), completedQuantity, rate);
	}

	private BigDecimal weightedExecutionRate(Collection<UUID> projectIds, LocalDate from, LocalDate to) {
		MapSqlParameterSource params = ids(projectIds);
		StringBuilder sql = new StringBuilder("""
				with per_activity as (
				    select a.id,
				           coalesce(a.weight, 1) as weight,
				           case when a.quantity is not null and a.quantity > 0 then
				                coalesce(sum(ap.quantity_completed) filter (where ap.status = 'VALIDATED'), 0)
				                * 100.0 / a.quantity
				           end as rate
				    from project_activities a
				    left join activity_progress ap on ap.activity_id = a.id
				""");
		if (from != null) {
			sql.append(" and ap.reported_at >= :fromDate");
			params.addValue("fromDate", from);
		}
		if (to != null) {
			sql.append(" and ap.reported_at <= :toDate");
			params.addValue("toDate", to);
		}
		sql.append("""
				    where a.project_id in (:ids)
				""");
		if (from != null) {
			sql.append(" and (a.end_date is null or a.end_date >= :fromDate)");
		}
		if (to != null) {
			sql.append(" and (a.start_date is null or a.start_date <= :toDate)");
		}
		sql.append("""
				    group by a.id, a.quantity, a.weight
				)
				select case when coalesce(sum(weight) filter (where rate is not null), 0) > 0
				            then sum(rate * weight) filter (where rate is not null)
				                 / sum(weight) filter (where rate is not null)
				       end
				from per_activity
				""");
		return jdbc.queryForObject(sql.toString(), params, BigDecimal.class);
	}

	public List<ActivityStatusCount> activityStatusCounts(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		String sql = "select status, count(*) as cnt from project_activities where project_id in (:ids) group by status";
		return jdbc.query(sql, ids(projectIds),
				(rs, i) -> new ActivityStatusCount(rs.getString("status"), rs.getLong("cnt")));
	}

	public CorrectiveActionTotals correctiveActionTotals(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return CorrectiveActionTotals.empty();
		}
		String sql = """
				select count(*) as total,
				       count(*) filter (where status = 'OPEN') as open,
				       count(*) filter (where status = 'IN_PROGRESS') as in_progress,
				       count(*) filter (where status = 'DONE') as done,
				       count(*) filter (where status = 'CANCELLED') as cancelled,
				       count(*) filter (where due_date < current_date and status in ('OPEN','IN_PROGRESS')) as overdue,
				       count(*) filter (where priority = 'CRITICAL' and status in ('OPEN','IN_PROGRESS')) as critical_open
				from corrective_actions
				where project_id in (:ids)
				""";
		return jdbc.queryForObject(sql, ids(projectIds), (rs, i) -> new CorrectiveActionTotals(rs.getLong("total"),
				rs.getLong("open"), rs.getLong("in_progress"), rs.getLong("done"), rs.getLong("cancelled"),
				rs.getLong("overdue"), rs.getLong("critical_open")));
	}

	// ------------------------------------------------------------------
	// Bénéficiaires et interventions M8
	// ------------------------------------------------------------------

	public BeneficiaryTotals beneficiaryTotals(Collection<UUID> projectIds, LocalDate from, LocalDate to) {
		if (isEmpty(projectIds)) {
			return BeneficiaryTotals.empty();
		}
		long unique = countDistinctBeneficiaries(projectIds, from, to);
		Map<String, Long> byDirect = groupCount("""
				select bp.direct_indirect as key, count(distinct bp.beneficiary_id) as cnt
				from beneficiary_projects bp
				where bp.project_id in (:ids)%s
				group by bp.direct_indirect
				""", projectIds, from, to, "bp.registered_at::date");
		long direct = byDirect.getOrDefault("DIRECT", 0L);
		long indirect = byDirect.getOrDefault("INDIRECT", 0L);
		Map<String, Long> byGender = groupCount("""
				select coalesce(b.gender, 'UNKNOWN') as key, count(distinct b.id) as cnt
				from beneficiaries b
				join beneficiary_projects bp on bp.beneficiary_id = b.id
				where bp.project_id in (:ids)%s
				group by coalesce(b.gender, 'UNKNOWN')
				""", projectIds, from, to, "bp.registered_at::date");
		Map<String, Long> byAge = groupCount("""
				select case
				         when b.birth_date is null then 'UNKNOWN'
				         when date_part('year', age(b.birth_date)) < 5 then '0-4'
				         when date_part('year', age(b.birth_date)) < 15 then '5-14'
				         when date_part('year', age(b.birth_date)) < 25 then '15-24'
				         when date_part('year', age(b.birth_date)) < 60 then '25-59'
				         else '60+'
				       end as key,
				       count(distinct b.id) as cnt
				from beneficiaries b
				join beneficiary_projects bp on bp.beneficiary_id = b.id
				where bp.project_id in (:ids)%s
				group by 1
				""", projectIds, from, to, "bp.registered_at::date");
		long households = countDistinctHouseholds(projectIds, from, to);
		long interventions = countInterventions(projectIds, from, to, false);
		long validatedInterventions = countInterventions(projectIds, from, to, true);
		return new BeneficiaryTotals(unique, direct, indirect, households, interventions, validatedInterventions,
				byGender, byAge);
	}

	private long countDistinctBeneficiaries(Collection<UUID> projectIds, LocalDate from, LocalDate to) {
		MapSqlParameterSource params = ids(projectIds);
		StringBuilder sql = new StringBuilder("""
				select count(distinct beneficiary_id) from (
				    select bp.beneficiary_id from beneficiary_projects bp where bp.project_id in (:ids)
				""");
		appendPeriod(sql, params, "bp.registered_at::date", from, to);
		sql.append("""
				    union
				    select i.beneficiary_id from interventions i
				    where i.project_id in (:ids) and i.beneficiary_id is not null and i.status = 'VALIDATED'
				""");
		appendPeriod(sql, params, "i.occurred_at", from, to);
		sql.append(") u");
		Long value = jdbc.queryForObject(sql.toString(), params, Long.class);
		return value == null ? 0 : value;
	}

	private long countDistinctHouseholds(Collection<UUID> projectIds, LocalDate from, LocalDate to) {
		MapSqlParameterSource params = ids(projectIds);
		StringBuilder sql = new StringBuilder("""
				select count(distinct i.household_id) from interventions i
				where i.project_id in (:ids) and i.household_id is not null and i.status = 'VALIDATED'
				""");
		appendPeriod(sql, params, "i.occurred_at", from, to);
		Long value = jdbc.queryForObject(sql.toString(), params, Long.class);
		return value == null ? 0 : value;
	}

	private long countInterventions(Collection<UUID> projectIds, LocalDate from, LocalDate to, boolean validatedOnly) {
		MapSqlParameterSource params = ids(projectIds);
		StringBuilder sql = new StringBuilder("select count(*) from interventions i where i.project_id in (:ids)");
		if (validatedOnly) {
			sql.append(" and i.status = 'VALIDATED'");
		}
		appendPeriod(sql, params, "i.occurred_at", from, to);
		Long value = jdbc.queryForObject(sql.toString(), params, Long.class);
		return value == null ? 0 : value;
	}

	private Map<String, Long> groupCount(String template, Collection<UUID> projectIds, LocalDate from, LocalDate to,
			String dateColumn) {
		MapSqlParameterSource params = ids(projectIds);
		StringBuilder period = new StringBuilder();
		appendPeriod(period, params, dateColumn, from, to);
		String sql = String.format(Locale.ROOT, template, period);
		Map<String, Long> out = new LinkedHashMap<>();
		jdbc.query(sql, params, rs -> {
			out.put(rs.getString("key"), rs.getLong("cnt"));
		});
		return out;
	}

	public List<ProjectBeneficiaryRow> projectBeneficiaryRows(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		String sql = """
				select bp.project_id,
				       count(distinct bp.beneficiary_id) as unique_count,
				       count(distinct bp.beneficiary_id) filter (where bp.direct_indirect = 'DIRECT') as direct_count,
				       count(distinct bp.beneficiary_id) filter (where bp.direct_indirect = 'INDIRECT') as indirect_count
				from beneficiary_projects bp
				where bp.project_id in (:ids)
				group by bp.project_id
				""";
		return jdbc.query(sql, ids(projectIds), (rs, i) -> new ProjectBeneficiaryRow(rs.getObject("project_id", UUID.class),
				rs.getLong("unique_count"), rs.getLong("direct_count"), rs.getLong("indirect_count")));
	}

	// ------------------------------------------------------------------
	// Risques M9
	// ------------------------------------------------------------------

	public RiskTotals riskTotals(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return RiskTotals.empty();
		}
		String sql = """
				select count(*) as total,
				       count(*) filter (where status = 'OPEN') as open,
				       count(*) filter (where status = 'UNDER_MONITORING') as monitoring,
				       count(*) filter (where status = 'MITIGATED') as mitigated,
				       count(*) filter (where status = 'CLOSED') as closed,
				       count(*) filter (where criticality >= 16) as critical,
				       count(*) filter (where criticality between 10 and 15) as high,
				       count(*) filter (where criticality between 5 and 9) as medium,
				       count(*) filter (where criticality <= 4) as low
				from risks
				where project_id in (:ids)
				""";
		RiskTotals risks = jdbc.queryForObject(sql, ids(projectIds),
				(rs, i) -> new RiskTotals(rs.getLong("total"), rs.getLong("open"), rs.getLong("monitoring"),
						rs.getLong("mitigated"), rs.getLong("closed"), rs.getLong("critical"), rs.getLong("high"),
						rs.getLong("medium"), rs.getLong("low"), 0, 0, 0));
		String mitigationSql = """
				select count(*) as total,
				       count(*) filter (where rm.status in ('PLANNED','IN_PROGRESS')) as open,
				       count(*) filter (where rm.due_date < current_date and rm.status in ('PLANNED','IN_PROGRESS')) as overdue
				from risk_mitigations rm
				join risks r on r.id = rm.risk_id
				where r.project_id in (:ids)
				""";
		MitigationTotals mitigations = jdbc.queryForObject(mitigationSql, ids(projectIds),
				(rs, i) -> new MitigationTotals(rs.getLong("total"), rs.getLong("open"), rs.getLong("overdue")));
		return new RiskTotals(risks.total(), risks.open(), risks.monitoring(), risks.mitigated(), risks.closed(),
				risks.critical(), risks.high(), risks.medium(), risks.low(), mitigations.total(), mitigations.open(),
				mitigations.overdue());
	}

	public List<RiskCell> riskHeatmap(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		String sql = """
				select probability, impact, count(*) as cnt
				from risks
				where project_id in (:ids)
				group by probability, impact
				order by probability, impact
				""";
		return jdbc.query(sql, ids(projectIds),
				(rs, i) -> new RiskCell(rs.getInt("probability"), rs.getInt("impact"), rs.getLong("cnt")));
	}

	// ------------------------------------------------------------------
	// Évaluations et recommandations M7
	// ------------------------------------------------------------------

	public EvaluationTotals evaluationTotals(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return EvaluationTotals.empty();
		}
		String evalSql = """
				select count(*) as total,
				       count(*) filter (where status = 'PLANNED') as planned,
				       count(*) filter (where status = 'DRAFT') as draft,
				       count(*) filter (where status = 'SUBMITTED') as submitted,
				       count(*) filter (where status = 'APPROVED') as approved,
				       count(*) filter (where status = 'PUBLISHED') as published
				from evaluations
				where project_id in (:ids)
				""";
		EvaluationTotals evals = jdbc.queryForObject(evalSql, ids(projectIds),
				(rs, i) -> new EvaluationTotals(rs.getLong("total"), rs.getLong("planned"), rs.getLong("draft"),
						rs.getLong("submitted"), rs.getLong("approved"), rs.getLong("published"), 0, 0, 0, 0, 0, 0));
		String recSql = """
				select count(*) as total,
				       count(*) filter (where rec.status = 'OPEN') as open,
				       count(*) filter (where rec.status = 'IN_PROGRESS') as in_progress,
				       count(*) filter (where rec.status = 'IMPLEMENTED') as implemented,
				       count(*) filter (where rec.status = 'VERIFIED') as verified,
				       count(*) filter (where rec.status = 'CANCELLED') as cancelled
				from recommendations rec
				join evaluations e on e.id = rec.evaluation_id
				where e.project_id in (:ids)
				""";
		RecommendationTotals recs = jdbc.queryForObject(recSql, ids(projectIds),
				(rs, i) -> new RecommendationTotals(rs.getLong("total"), rs.getLong("open"), rs.getLong("in_progress"),
						rs.getLong("implemented"), rs.getLong("verified"), rs.getLong("cancelled")));
		return new EvaluationTotals(evals.total(), evals.planned(), evals.draft(), evals.submitted(), evals.approved(),
				evals.published(), recs.total(), recs.open(), recs.inProgress(), recs.implemented(), recs.verified(),
				recs.cancelled());
	}

	public List<RecommendationStatusCount> recommendationStatusCounts(Collection<UUID> projectIds) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		String sql = """
				select rec.status, count(*) as cnt
				from recommendations rec
				join evaluations e on e.id = rec.evaluation_id
				where e.project_id in (:ids)
				group by rec.status
				""";
		return jdbc.query(sql, ids(projectIds),
				(rs, i) -> new RecommendationStatusCount(rs.getString("status"), rs.getLong("cnt")));
	}

	// ------------------------------------------------------------------
	// Géographie et zones
	// ------------------------------------------------------------------

	/**
	 * Projets dont au moins une zone (région, département, commune ou village)
	 * appartient aux régions demandées. Sert au filtrage transverse M6.
	 */
	public List<UUID> projectIdsForRegions(Collection<UUID> regionIds) {
		if (isEmpty(regionIds)) {
			return List.of();
		}
		String sql = """
				select distinct pz.project_id
				from project_zones pz
				left join departments d on d.id = pz.department_id
				left join communes c on c.id = pz.commune_id
				left join departments cd on cd.id = c.department_id
				left join villages v on v.id = pz.village_id
				left join communes vc on vc.id = v.commune_id
				left join departments vd on vd.id = vc.department_id
				where pz.region_id in (:regionIds)
				   or d.region_id in (:regionIds)
				   or cd.region_id in (:regionIds)
				   or vd.region_id in (:regionIds)
				""";
		return jdbc.queryForList(sql, new MapSqlParameterSource("regionIds", regionIds), UUID.class);
	}

	/**
	 * Projets dont au moins une zone est couverte par l'affectation géographique
	 * (un seul niveau renseigné à la fois côté user_role_assignments).
	 */
	public List<UUID> projectIdsForZone(UUID regionId, UUID departmentId, UUID communeId, UUID villageId) {
		if (regionId == null && departmentId == null && communeId == null && villageId == null) {
			return List.of();
		}
		String sql = """
				select distinct pz.project_id
				from project_zones pz
				left join departments d on d.id = pz.department_id
				left join communes c on c.id = pz.commune_id
				left join departments cd on cd.id = c.department_id
				left join villages v on v.id = pz.village_id
				left join communes vc on vc.id = v.commune_id
				left join departments vd on vd.id = vc.department_id
				where (cast(:regionId as uuid) is null
				       or pz.region_id = :regionId or d.region_id = :regionId
				       or cd.region_id = :regionId or vd.region_id = :regionId)
				  and (cast(:departmentId as uuid) is null
				       or pz.department_id = :departmentId or cd.id = :departmentId
				       or vd.id = :departmentId)
				  and (cast(:communeId as uuid) is null
				       or pz.commune_id = :communeId or vc.id = :communeId)
				  and (cast(:villageId as uuid) is null or pz.village_id = :villageId)
				""";
		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("regionId", regionId)
				.addValue("departmentId", departmentId)
				.addValue("communeId", communeId)
				.addValue("villageId", villageId);
		return jdbc.queryForList(sql, params, UUID.class);
	}

	public List<ZoneRow> zoneBreakdown(Collection<UUID> projectIds, String level, Collection<UUID> regionIds) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		ZoneLevel zoneLevel = ZoneLevel.parse(level);
		MapSqlParameterSource params = ids(projectIds);
		String baseSql = zoneBaseSql(zoneLevel, regionIds, params);
		Map<UUID, ZoneRow> zones = new LinkedHashMap<>();
		jdbc.query(baseSql, params, rs -> {
			UUID id = rs.getObject("id", UUID.class);
			zones.put(id, new ZoneRow(id, zoneLevel.name(), rs.getString("code"), rs.getString("name"),
					rs.getLong("project_count"), 0, 0, 0, 0, 0, rs.getBigDecimal("budget")));
		});
		if (zones.isEmpty()) {
			return List.of();
		}
		applyActivityZoneRows(zones, projectIds, zoneLevel);
		applyBeneficiaryZoneRows(zones, projectIds, zoneLevel);
		applyInterventionZoneRows(zones, projectIds, zoneLevel);
		return List.copyOf(zones.values());
	}

	private String zoneBaseSql(ZoneLevel level, Collection<UUID> regionIds, MapSqlParameterSource params) {
		String table;
		String column;
		String regionJoin;
		switch (level) {
			case REGION -> {
				table = "regions";
				column = "region_id";
				regionJoin = "";
			}
			case DEPARTMENT -> {
				table = "departments";
				column = "department_id";
				regionJoin = " join regions r on r.id = z.region_id";
			}
			case COMMUNE -> {
				table = "communes";
				column = "commune_id";
				regionJoin = " join departments d on d.id = z.department_id join regions r on r.id = d.region_id";
			}
			default -> {
				table = "villages";
				column = "village_id";
				regionJoin = " join communes c on c.id = z.commune_id join departments d on d.id = c.department_id"
						+ " join regions r on r.id = d.region_id";
			}
		}
		String regionFilter = "";
		if (regionIds != null && !regionIds.isEmpty()) {
			params.addValue("regionIds", regionIds);
			if (level == ZoneLevel.REGION) {
				regionFilter = " where z.id in (:regionIds)";
			} else {
				regionFilter = " where r.id in (:regionIds)";
			}
		}
		return """
				with zp as (
				    select distinct pz.project_id, pz.%s as zone_id
				    from project_zones pz
				    where pz.project_id in (:ids)
				)
				select z.id, z.code, z.name,
				       count(zp.project_id) as project_count,
				       coalesce(sum(p.budget_amount), 0) as budget
				from %s z
				join zp on zp.zone_id = z.id
				join projects p on p.id = zp.project_id
				%s
				%s
				group by z.id, z.code, z.name
				order by z.name
				""".formatted(column, table, regionJoin, regionFilter);
	}

	private void applyActivityZoneRows(Map<UUID, ZoneRow> zones, Collection<UUID> projectIds, ZoneLevel level) {
		MapSqlParameterSource params = ids(projectIds);
		String column = level.projectZoneColumn();
		String sql = """
				select pz.%s as zone_id,
				       count(*) as total,
				       count(*) filter (where a.status = 'ACHEVEE') as completed,
				       count(*) filter (where a.status = 'EN_RETARD'
				           or (a.end_date < current_date and a.status not in ('ACHEVEE','ANNULEE'))) as delayed
				from project_activities a
				join project_zones pz on pz.id = a.zone_id
				where a.project_id in (:ids)
				group by pz.%s
				""".formatted(column, column);
		jdbc.query(sql, params, rs -> {
			ZoneRow row = zones.get(rs.getObject("zone_id", UUID.class));
			if (row != null) {
				row.setActivityCount(rs.getLong("total"));
				row.setCompletedActivities(rs.getLong("completed"));
				row.setDelayedActivities(rs.getLong("delayed"));
			}
		});
	}

	private void applyBeneficiaryZoneRows(Map<UUID, ZoneRow> zones, Collection<UUID> projectIds, ZoneLevel level) {
		MapSqlParameterSource params = ids(projectIds);
		String zoneExpression = level.beneficiaryZoneExpression();
		String sql = """
				select %s as zone_id, count(distinct bp.beneficiary_id) as cnt
				from beneficiary_projects bp
				join beneficiaries b on b.id = bp.beneficiary_id
				left join villages v on v.id = b.village_id
				left join communes c on c.id = v.commune_id
				left join departments d on d.id = c.department_id
				left join regions r on r.id = d.region_id
				where bp.project_id in (:ids) and %s is not null
				group by %s
				""".formatted(zoneExpression, zoneExpression, zoneExpression);
		jdbc.query(sql, params, rs -> {
			ZoneRow row = zones.get(rs.getObject("zone_id", UUID.class));
			if (row != null) {
				row.setBeneficiaryCount(rs.getLong("cnt"));
			}
		});
	}

	private void applyInterventionZoneRows(Map<UUID, ZoneRow> zones, Collection<UUID> projectIds, ZoneLevel level) {
		MapSqlParameterSource params = ids(projectIds);
		String column = level.projectZoneColumn();
		String sql = """
				select pz.%s as zone_id, count(*) as cnt
				from interventions i
				join project_activities a on a.id = i.activity_id
				join project_zones pz on pz.id = a.zone_id
				where i.project_id in (:ids) and i.status = 'VALIDATED'
				group by pz.%s
				""".formatted(column, column);
		jdbc.query(sql, params, rs -> {
			ZoneRow row = zones.get(rs.getObject("zone_id", UUID.class));
			if (row != null) {
				row.setInterventionCount(rs.getLong("cnt"));
			}
		});
	}

	// ------------------------------------------------------------------
	// Séries temporelles
	// ------------------------------------------------------------------

	public List<SeriesRow> activityCompletedSeries(Collection<UUID> projectIds, LocalDate from, LocalDate to,
			String granularity) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		TimeBucket bucket = TimeBucket.parse(granularity);
		MapSqlParameterSource params = ids(projectIds);
		String dateExpr = "coalesce(a.actual_end_date, a.completed_at::date)";
		StringBuilder sql = new StringBuilder("""
				select %s as period, min(%s)::date as period_start,
				       max(%s)::date as period_end, count(*) as value
				from project_activities a
				where a.project_id in (:ids) and a.status = 'ACHEVEE' and %s is not null
				""".formatted(bucket.selectExpression(dateExpr), bucket.truncExpression(dateExpr),
				bucket.endExpression(dateExpr), dateExpr));
		appendPeriod(sql, params, dateExpr, from, to);
		sql.append(" group by 1 order by 1");
		return querySeries(sql.toString(), params);
	}

	public List<SeriesRow> activityQuantitySeries(Collection<UUID> projectIds, LocalDate from, LocalDate to,
			String granularity) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		TimeBucket bucket = TimeBucket.parse(granularity);
		MapSqlParameterSource params = ids(projectIds);
		String dateExpr = "ap.reported_at";
		StringBuilder sql = new StringBuilder("""
				select %s as period, min(%s)::date as period_start,
				       max(%s)::date as period_end, coalesce(sum(ap.quantity_completed), 0) as value
				from activity_progress ap
				where ap.project_id in (:ids) and ap.status = 'VALIDATED'
				""".formatted(bucket.selectExpression(dateExpr), bucket.truncExpression(dateExpr),
				bucket.endExpression(dateExpr)));
		appendPeriod(sql, params, dateExpr, from, to);
		sql.append(" group by 1 order by 1");
		return querySeries(sql.toString(), params);
	}

	public List<SeriesRow> interventionSeries(Collection<UUID> projectIds, LocalDate from, LocalDate to,
			String granularity) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		TimeBucket bucket = TimeBucket.parse(granularity);
		MapSqlParameterSource params = ids(projectIds);
		String dateExpr = "i.occurred_at";
		StringBuilder sql = new StringBuilder("""
				select %s as period, min(%s)::date as period_start,
				       max(%s)::date as period_end, count(*) as value
				from interventions i
				where i.project_id in (:ids) and i.status = 'VALIDATED'
				""".formatted(bucket.selectExpression(dateExpr), bucket.truncExpression(dateExpr),
				bucket.endExpression(dateExpr)));
		appendPeriod(sql, params, dateExpr, from, to);
		sql.append(" group by 1 order by 1");
		return querySeries(sql.toString(), params);
	}

	public List<SeriesRow> beneficiarySeries(Collection<UUID> projectIds, LocalDate from, LocalDate to,
			String granularity) {
		if (isEmpty(projectIds)) {
			return List.of();
		}
		TimeBucket bucket = TimeBucket.parse(granularity);
		MapSqlParameterSource params = ids(projectIds);
		String dateExpr = "i.occurred_at";
		StringBuilder sql = new StringBuilder("""
				select %s as period, min(%s)::date as period_start,
				       max(%s)::date as period_end, count(distinct i.beneficiary_id) as value
				from interventions i
				where i.project_id in (:ids) and i.status = 'VALIDATED' and i.beneficiary_id is not null
				""".formatted(bucket.selectExpression(dateExpr), bucket.truncExpression(dateExpr),
				bucket.endExpression(dateExpr)));
		appendPeriod(sql, params, dateExpr, from, to);
		sql.append(" group by 1 order by 1");
		return querySeries(sql.toString(), params);
	}

	private List<SeriesRow> querySeries(String sql, MapSqlParameterSource params) {
		return jdbc.query(sql, params, (rs, i) -> new SeriesRow(rs.getString("period"),
				rs.getObject("period_start", LocalDate.class), rs.getObject("period_end", LocalDate.class),
				rs.getBigDecimal("value")));
	}

	// ------------------------------------------------------------------
	// Helpers
	// ------------------------------------------------------------------

	private static MapSqlParameterSource ids(Collection<UUID> projectIds) {
		return new MapSqlParameterSource("ids", projectIds);
	}

	private static boolean isEmpty(Collection<?> values) {
		return values == null || values.isEmpty();
	}

	private static void appendActivityPeriod(StringBuilder sql, MapSqlParameterSource params, LocalDate from,
			LocalDate to) {
		if (from != null) {
			sql.append(" and (end_date is null or end_date >= :fromDate)");
			params.addValue("fromDate", from);
		}
		if (to != null) {
			sql.append(" and (start_date is null or start_date <= :toDate)");
			params.addValue("toDate", to);
		}
	}

	private static void appendProgressPeriod(StringBuilder sql, MapSqlParameterSource params, LocalDate from,
			LocalDate to) {
		if (from != null) {
			sql.append(" and ap.reported_at >= :fromDate");
			params.addValue("fromDate", from);
		}
		if (to != null) {
			sql.append(" and ap.reported_at <= :toDate");
			params.addValue("toDate", to);
		}
	}

	private static void appendPeriod(StringBuilder sql, MapSqlParameterSource params, String column, LocalDate from,
			LocalDate to) {
		if (from != null) {
			sql.append(" and ").append(column).append(" >= :fromDate");
			params.addValue("fromDate", from);
		}
		if (to != null) {
			sql.append(" and ").append(column).append(" <= :toDate");
			params.addValue("toDate", to);
		}
	}

	public record ProjectStatusCount(String status, long count) {
	}

	public record ProjectBudgetRow(String currency, BigDecimal planned) {
	}

	public record BudgetLineRow(String currency, long lineCount, BigDecimal planned, BigDecimal committed,
			BigDecimal actual) {
	}

	public record ProjectActivityRow(UUID projectId, long total, long completed, long inProgress, long delayed,
			long blocked, long overdue) {
	}

	public record ProjectBeneficiaryRow(UUID projectId, long uniqueCount, long directCount, long indirectCount) {
	}

	public record ActivityStatusCount(String status, long count) {
	}

	public record RecommendationStatusCount(String status, long count) {
	}

	public record SeriesRow(String period, LocalDate periodStart, LocalDate periodEnd, BigDecimal value) {
	}

	public record RiskCell(int probability, int impact, long count) {
	}

	public record ActivityTotals(long total, long completed, long inProgress, long delayed, long planned, long blocked,
			long overdue, BigDecimal plannedQuantity, BigDecimal completedQuantity, BigDecimal executionRate) {
		public static ActivityTotals empty() {
			return new ActivityTotals(0, 0, 0, 0, 0, 0, 0, BigDecimal.ZERO, BigDecimal.ZERO, null);
		}
	}

	public record BeneficiaryTotals(long unique, long direct, long indirect, long households, long interventions,
			long validatedInterventions, Map<String, Long> byGender, Map<String, Long> byAge) {
		public static BeneficiaryTotals empty() {
			return new BeneficiaryTotals(0, 0, 0, 0, 0, 0, Map.of(), Map.of());
		}
	}

	public record RiskTotals(long total, long open, long monitoring, long mitigated, long closed, long critical,
			long high, long medium, long low, long mitigations, long openMitigations, long overdueMitigations) {
		public static RiskTotals empty() {
			return new RiskTotals(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
		}
	}

	public record MitigationTotals(long total, long open, long overdue) {
	}

	public record CorrectiveActionTotals(long total, long open, long inProgress, long done, long cancelled,
			long overdue, long criticalOpen) {
		public static CorrectiveActionTotals empty() {
			return new CorrectiveActionTotals(0, 0, 0, 0, 0, 0, 0);
		}
	}

	public record EvaluationTotals(long total, long planned, long draft, long submitted, long approved, long published,
			long recommendations, long openRecommendations, long inProgressRecommendations, long implementedRecommendations,
			long verifiedRecommendations, long cancelledRecommendations) {
		public static EvaluationTotals empty() {
			return new EvaluationTotals(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
		}
	}

	public record RecommendationTotals(long total, long open, long inProgress, long implemented, long verified,
			long cancelled) {
	}

	public static final class ZoneRow {
		private final UUID id;
		private final String level;
		private final String code;
		private final String name;
		private final long projectCount;
		private long activityCount;
		private long completedActivities;
		private long delayedActivities;
		private long beneficiaryCount;
		private long interventionCount;
		private final BigDecimal budget;

		public ZoneRow(UUID id, String level, String code, String name, long projectCount, long activityCount,
				long completedActivities, long delayedActivities, long beneficiaryCount, long interventionCount,
				BigDecimal budget) {
			this.id = id;
			this.level = level;
			this.code = code;
			this.name = name;
			this.projectCount = projectCount;
			this.activityCount = activityCount;
			this.completedActivities = completedActivities;
			this.delayedActivities = delayedActivities;
			this.beneficiaryCount = beneficiaryCount;
			this.interventionCount = interventionCount;
			this.budget = budget;
		}

		public UUID id() { return id; }
		public String level() { return level; }
		public String code() { return code; }
		public String name() { return name; }
		public long projectCount() { return projectCount; }
		public long activityCount() { return activityCount; }
		public long completedActivities() { return completedActivities; }
		public long delayedActivities() { return delayedActivities; }
		public long beneficiaryCount() { return beneficiaryCount; }
		public long interventionCount() { return interventionCount; }
		public BigDecimal budget() { return budget; }

		public void setActivityCount(long activityCount) { this.activityCount = activityCount; }
		public void setCompletedActivities(long completedActivities) { this.completedActivities = completedActivities; }
		public void setDelayedActivities(long delayedActivities) { this.delayedActivities = delayedActivities; }
		public void setBeneficiaryCount(long beneficiaryCount) { this.beneficiaryCount = beneficiaryCount; }
		public void setInterventionCount(long interventionCount) { this.interventionCount = interventionCount; }
	}

	public enum ZoneLevel {
		REGION, DEPARTMENT, COMMUNE, VILLAGE;

		public static ZoneLevel parse(String value) {
			if (value == null || value.isBlank()) {
				return REGION;
			}
			try {
				return ZoneLevel.valueOf(value.trim().toUpperCase(Locale.ROOT));
			} catch (IllegalArgumentException ex) {
				throw new com.ong.se.common.error.ValidationException("zoneLevel", "REGION, DEPARTMENT, COMMUNE ou VILLAGE attendu");
			}
		}

		public String projectZoneColumn() {
			return switch (this) {
				case REGION -> "region_id";
				case DEPARTMENT -> "department_id";
				case COMMUNE -> "commune_id";
				case VILLAGE -> "village_id";
			};
		}

		public String beneficiaryZoneExpression() {
			return switch (this) {
				case REGION -> "r.id";
				case DEPARTMENT -> "d.id";
				case COMMUNE -> "c.id";
				case VILLAGE -> "v.id";
			};
		}
	}

	private enum TimeBucket {
		DAY("day", "YYYY-MM-DD", "1 day"),
		WEEK("week", "IYYY-\"W\"IW", "1 week"),
		MONTH("month", "YYYY-MM", "1 month"),
		QUARTER("quarter", "YYYY-\"Q\"Q", "3 months"),
		YEAR("year", "YYYY", "1 year");

		private final String unit;
		private final String format;
		private final String interval;

		TimeBucket(String unit, String format, String interval) {
			this.unit = unit;
			this.format = format;
			this.interval = interval;
		}

		public static TimeBucket parse(String value) {
			if (value == null || value.isBlank()) {
				return MONTH;
			}
			try {
				return TimeBucket.valueOf(value.trim().toUpperCase(Locale.ROOT));
			} catch (IllegalArgumentException ex) {
				throw new com.ong.se.common.error.ValidationException("granularity", "DAY, WEEK, MONTH, QUARTER ou YEAR attendu");
			}
		}

		public String selectExpression(String dateExpression) {
			return "to_char(date_trunc('" + unit + "', " + dateExpression + "), '" + format + "')";
		}

		public String truncExpression(String dateExpression) {
			return "date_trunc('" + unit + "', " + dateExpression + ")";
		}

		public String endExpression(String dateExpression) {
			return "(date_trunc('" + unit + "', " + dateExpression + ") + interval '" + interval + "')";
		}
	}
}
