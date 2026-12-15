// Dossier complet d'une composante : tout ce qui est relié à ses activités, en une lecture.
package com.ong.se.dashboard.synthesis;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.api.PageMeta;
import com.ong.se.common.api.PageResponse;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.indicator.api.dto.PerformanceView;
import com.ong.se.indicator.application.IndicatorService;

/**
 * Le lien avec la composante passe toujours par ses activités (sous-composante -> activité).
 * Chaque bloc respecte le droit de lecture de son module : sans le droit, le bloc vaut null
 * et l'écran l'omet. Les bénéficiaires ne sont donnés qu'en chiffres agrégés, jamais nominatifs.
 */
@Service
public class ComponentDossierService {

	private final NamedParameterJdbcTemplate jdbc;
	private final ScopeGuard scopeGuard;
	private final IndicatorService indicators;

	public ComponentDossierService(JdbcTemplate jdbcTemplate, ScopeGuard scopeGuard, IndicatorService indicators) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
		this.scopeGuard = scopeGuard;
		this.indicators = indicators;
	}

	public record ComponentInfo(UUID id, String code, String name, String description, String axisCode,
			String axisName) {
	}

	public record ActivityInfo(UUID id, String code, String name, String subcomponentCode, String status,
			LocalDate startDate, LocalDate endDate, LocalDate actualStartDate, LocalDate actualEndDate,
			String responsible, String blockedReason, long interventions, long beneficiaries) {
	}

	public record Count(String key, long value) {
	}

	public record Beneficiaries(long unique, long women, long men, long direct, long indirect, long interventions,
			List<Count> vulnerability) {
	}

	public record ExpenseLine(UUID id, String reference, String object, String activityCode, String supplier,
			BigDecimal amount, String status, LocalDate paidAt) {
	}

	public record IndicatorLine(UUID id, String code, String title, String unit, String level, BigDecimal baseline,
			BigDecimal target, BigDecimal realised, BigDecimal rate) {
	}

	public record RiskLine(UUID id, String code, String title, String criticality, String status,
			String activityCode) {
	}

	public record MilestoneLine(UUID id, String title, LocalDate plannedDate, Instant completedAt,
			String activityCode) {
	}

	public record ActionLine(UUID id, String action, String status, LocalDate dueDate, Integer progress,
			String activityCode) {
	}

	public record TeamMember(String name, String role, String activityCode) {
	}

	/** Un bénéficiaire servi par la composante ; champs masqués selon les droits. */
	public record BeneficiaryLine(UUID id, String name, String gender, Integer age, String village,
			String vulnerability, List<String> activityCodes, long interventions, LocalDate lastServedAt) {
	}

	public record Dossier(ComponentInfo component, List<ActivityInfo> activities, Beneficiaries beneficiaries,
			List<ExpenseLine> expenses, List<IndicatorLine> indicators, List<RiskLine> risks,
			List<MilestoneLine> milestones, List<ActionLine> correctiveActions, List<TeamMember> team) {
	}

	@Transactional(readOnly = true)
	public Dossier dossier(AuthenticatedUser user, UUID projectId, UUID componentId) {
		scopeGuard.requireProject(user.userId(), projectId);
		MapSqlParameterSource p = new MapSqlParameterSource("p", projectId).addValue("c", componentId);

		ComponentInfo component = jdbc.query("""
				select c.id, c.code, c.name, c.description, x.code as axis_code, x.name as axis_name
				from project_components c left join project_axes x on x.id = c.axis_id
				where c.id = :c and c.project_id = :p
				""", p, (rs, i) -> new ComponentInfo(rs.getObject("id", UUID.class), rs.getString("code"),
				rs.getString("name"), rs.getString("description"), rs.getString("axis_code"),
				rs.getString("axis_name"))).stream().findFirst()
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."));

		return new Dossier(component, activities(p),
				has("beneficiary:read", "beneficiary:stats_unique", "dashboard:project:read") ? beneficiaries(p) : null,
				has("finance:read") ? expenses(p) : null,
				has("indicator:read") ? indicators(user, p) : null,
				has("risk:read") ? risks(p) : null,
				milestones(p),
				has("corrective_action:read", "progress:read") ? actions(p) : null,
				team(p));
	}

	/**
	 * Bénéficiaires servis par la composante (ou par une de ses activités), page par page.
	 * Mêmes règles que le module Bénéficiaires : sans beneficiary:read_nominative le nom vaut
	 * « *** » et âge / sexe sont omis (la recherche par nom est alors ignorée) ; la vulnérabilité
	 * demande beneficiary:read_sensitive.
	 */
	@Transactional(readOnly = true)
	public PageResponse<BeneficiaryLine> beneficiaryList(AuthenticatedUser user, UUID projectId, UUID componentId,
			UUID activityId, String q, int page, int size) {
		scopeGuard.requireProject(user.userId(), projectId);
		boolean nominative = has("beneficiary:read_nominative");
		boolean sensitive = has("beneficiary:read_sensitive");
		int safeSize = Math.min(Math.max(size, 1), 100);
		int safePage = Math.max(page, 0);
		boolean search = nominative && q != null && !q.isBlank();

		MapSqlParameterSource p = new MapSqlParameterSource("p", projectId).addValue("c", componentId)
				.addValue("act", activityId).addValue("q", search ? "%" + q.trim() + "%" : null)
				.addValue("limit", safeSize).addValue("offset", safePage * safeSize);
		long[] total = { 0 }; // total de lignes, lu sur la première ligne (count over ())
		List<BeneficiaryLine> rows = jdbc.query("""
				with a as (%s),
				served as (
				  select i.beneficiary_id, array_agg(distinct a.code order by a.code) as codes,
				         count(*) as n, max(i.occurred_at) as last
				  from interventions i join a on a.id = i.activity_id
				  where i.status <> 'REJECTED' and i.beneficiary_id is not null
				    and (cast(:act as uuid) is null or i.activity_id = :act)
				  group by i.beneficiary_id
				)
				select b.id, b.full_name, b.gender,
				       coalesce(b.age_years, extract(year from age(b.birth_date))::int) as age,
				       v.name as village, b.vulnerability_category, s.codes, s.n, s.last,
				       count(*) over () as total
				from served s join beneficiaries b on b.id = s.beneficiary_id
				left join villages v on v.id = b.village_id
				where (cast(:q as text) is null or b.full_name ilike :q)
				order by b.full_name, b.id
				limit :limit offset :offset
				""".formatted(ACTIVITIES), p, (rs, i) -> {
			total[0] = rs.getLong("total");
			java.sql.Array codes = rs.getArray("codes");
			return new BeneficiaryLine(rs.getObject("id", UUID.class),
					nominative ? rs.getString("full_name") : "***",
					nominative ? rs.getString("gender") : null,
					nominative ? (Integer) rs.getObject("age") : null,
					rs.getString("village"),
					sensitive ? rs.getString("vulnerability_category") : null,
					codes == null ? List.of() : List.of((String[]) codes.getArray()),
					rs.getLong("n"), date(rs.getDate("last")));
		});
		int pages = (int) Math.ceil(total[0] / (double) safeSize);
		return new PageResponse<>(rows, new PageMeta(safePage, safeSize, total[0], pages, "name"));
	}

	// Les activités de la composante : réutilisée par toutes les requêtes ci-dessous.
	private static final String ACTIVITIES = """
			select a.* from project_activities a
			join project_subcomponents s on s.id = a.subcomponent_id
			where s.component_id = :c and a.project_id = :p
			""";

	private List<ActivityInfo> activities(MapSqlParameterSource p) {
		return jdbc.query("""
				with a as (%s)
				select a.id, a.code, a.name, s.code as sub_code, a.status, a.start_date, a.end_date,
				       a.actual_start_date, a.actual_end_date, a.blocked_reason,
				       nullif(trim(coalesce(u.first_name, '') || ' ' || coalesce(u.last_name, '')), '') as responsible,
				       (select count(*) from interventions i where i.activity_id = a.id and i.status <> 'REJECTED') as interventions,
				       (select count(distinct i.beneficiary_id) from interventions i
				         where i.activity_id = a.id and i.status <> 'REJECTED') as beneficiaries
				from a join project_subcomponents s on s.id = a.subcomponent_id
				left join users u on u.id = a.responsible_user_id
				order by s.code, a.code
				""".formatted(ACTIVITIES), p, (rs, i) -> new ActivityInfo(rs.getObject("id", UUID.class),
				rs.getString("code"), rs.getString("name"), rs.getString("sub_code"), rs.getString("status"),
				date(rs.getDate("start_date")), date(rs.getDate("end_date")), date(rs.getDate("actual_start_date")),
				date(rs.getDate("actual_end_date")), rs.getString("responsible"), rs.getString("blocked_reason"),
				rs.getLong("interventions"), rs.getLong("beneficiaries")));
	}

	/** Chiffres agrégés sur les interventions non rejetées des activités de la composante. */
	private Beneficiaries beneficiaries(MapSqlParameterSource p) {
		String base = """
				from interventions i join (%s) a on a.id = i.activity_id
				left join beneficiaries b on b.id = i.beneficiary_id
				where i.status <> 'REJECTED'
				""".formatted(ACTIVITIES);
		Map<String, Object> row = jdbc.queryForMap("""
				select count(distinct i.beneficiary_id) as uniq,
				       count(distinct i.beneficiary_id) filter (where b.gender = 'F') as women,
				       count(distinct i.beneficiary_id) filter (where b.gender = 'M') as men,
				       count(distinct i.beneficiary_id) filter (where i.direct_indirect = 'DIRECT') as direct,
				       count(distinct i.beneficiary_id) filter (where i.direct_indirect = 'INDIRECT') as indirect,
				       count(*) as total
				""" + base, p);
		List<Count> vulnerability = jdbc.query("""
				select coalesce(b.vulnerability_category, 'NONE') as k, count(distinct i.beneficiary_id) as v
				""" + base + " group by 1 order by 2 desc", p,
				(rs, i) -> new Count(rs.getString("k"), rs.getLong("v")));
		return new Beneficiaries(num(row.get("uniq")), num(row.get("women")), num(row.get("men")),
				num(row.get("direct")), num(row.get("indirect")), num(row.get("total")), vulnerability);
	}

	private List<ExpenseLine> expenses(MapSqlParameterSource p) {
		return jdbc.query("""
				select e.id, e.reference, e.object, a.code as activity_code, f.name as supplier,
				       coalesce(e.amount, e.estimated_amount) as amount, e.status,
				       (select max(pay.paid_at) from fin_payments pay where pay.expense_id = e.id) as paid_at
				from fin_expenses e join (%s) a on a.id = e.activity_id
				left join fin_suppliers f on f.id = e.supplier_id
				where e.status not in ('DRAFT', 'CANCELLED')
				order by e.created_at desc
				""".formatted(ACTIVITIES), p, (rs, i) -> new ExpenseLine(rs.getObject("id", UUID.class),
				rs.getString("reference"), rs.getString("object"), rs.getString("activity_code"),
				rs.getString("supplier"), rs.getBigDecimal("amount"), rs.getString("status"),
				date(rs.getDate("paid_at"))));
	}

	/** Indicateurs des résultats du cadre logique auxquels les activités sont rattachées. */
	private List<IndicatorLine> indicators(AuthenticatedUser user, MapSqlParameterSource p) {
		List<Map<String, Object>> rows = jdbc.queryForList("""
				select distinct ind.id, ind.code, ind.title, ind.unit, ind.level, ind.baseline
				from (%s) a
				join logframe_result_activities ra on ra.activity_id = a.id
				join logframe_result_indicators ri on ri.result_id = ra.result_id
				join indicators ind on ind.id = ri.indicator_id
				where ind.active
				order by ind.code
				""".formatted(ACTIVITIES), p);
		return rows.stream().map(row -> {
			UUID id = (UUID) row.get("id");
			PerformanceView perf = indicators.performance(user, id, null, null, null, null);
			return new IndicatorLine(id, (String) row.get("code"), (String) row.get("title"),
					(String) row.get("unit"), (String) row.get("level"), (BigDecimal) row.get("baseline"),
					perf.target(), perf.validatedRealisation(), perf.achievementRate());
		}).toList();
	}

	private List<RiskLine> risks(MapSqlParameterSource p) {
		return jdbc.query("""
				select r.id, r.code, r.title, r.criticality, r.status, a.code as activity_code
				from risks r join (%s) a on a.id = r.activity_id
				order by r.status = 'CLOSED', r.criticality desc nulls last
				""".formatted(ACTIVITIES), p, (rs, i) -> new RiskLine(rs.getObject("id", UUID.class),
				rs.getString("code"), rs.getString("title"), rs.getString("criticality"), rs.getString("status"),
				rs.getString("activity_code")));
	}

	private List<MilestoneLine> milestones(MapSqlParameterSource p) {
		return jdbc.query("""
				select m.id, m.title, m.planned_date, m.completed_at, a.code as activity_code
				from activity_milestones m join (%s) a on a.id = m.activity_id
				where m.active order by m.planned_date
				""".formatted(ACTIVITIES), p, (rs, i) -> new MilestoneLine(rs.getObject("id", UUID.class),
				rs.getString("title"), date(rs.getDate("planned_date")),
				rs.getTimestamp("completed_at") == null ? null : rs.getTimestamp("completed_at").toInstant(),
				rs.getString("activity_code")));
	}

	private List<ActionLine> actions(MapSqlParameterSource p) {
		return jdbc.query("""
				select k.id, k.action_description, k.status, k.due_date, k.progress_percent, a.code as activity_code
				from corrective_actions k join (%s) a on a.id = k.activity_id
				order by k.due_date nulls last
				""".formatted(ACTIVITIES), p, (rs, i) -> new ActionLine(rs.getObject("id", UUID.class),
				rs.getString("action_description"), rs.getString("status"), date(rs.getDate("due_date")),
				(Integer) rs.getObject("progress_percent"), rs.getString("activity_code")));
	}

	/** Responsables d'activité et personnes affectées. */
	private List<TeamMember> team(MapSqlParameterSource p) {
		return jdbc.query("""
				select distinct trim(u.first_name || ' ' || u.last_name) as name, x.role, x.activity_code from (
				  select a.responsible_user_id as user_id, 'Responsable' as role, a.code as activity_code
				  from (%1$s) a where a.responsible_user_id is not null
				  union
				  select s.user_id, coalesce(s.role_label, 'Membre'), a.code
				  from project_activity_assignments s join (%1$s) a on a.id = s.activity_id where s.active
				) x join users u on u.id = x.user_id
				order by x.activity_code, name
				""".formatted(ACTIVITIES), p, (rs, i) -> new TeamMember(rs.getString("name"), rs.getString("role"),
				rs.getString("activity_code")));
	}

	// Utilitaires ---------------------------------------------------------------------------

	/** Vrai si l'utilisateur a au moins un des droits (les droits sont les autorités Spring). */
	private static boolean has(String... permissions) {
		var auth = SecurityContextHolder.getContext().getAuthentication();
		if (auth == null) return false;
		List<String> granted = auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
		for (String permission : permissions) {
			if (granted.contains(permission)) return true;
		}
		return false;
	}

	private static LocalDate date(java.sql.Date value) {
		return value == null ? null : value.toLocalDate();
	}

	private static long num(Object value) {
		return value == null ? 0 : ((Number) value).longValue();
	}
}
