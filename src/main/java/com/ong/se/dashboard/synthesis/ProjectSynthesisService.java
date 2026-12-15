// Synthese d'execution d'un projet : la structure (axes, composantes, sous-composantes,
// activites) avec budget prevu, depense payee et avancement physique valide.
package com.ong.se.dashboard.synthesis;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;

/**
 * Depense d'une activite : les paiements des depenses rattachees a l'activite (bons payes,
 * petites depenses closes, avances soldees). Avancement physique : quantites validees sur la
 * quantite prevue. Les montants remontent de l'activite vers la sous-composante, la
 * composante et l'axe ; le budget d'un niveau est le sien s'il est saisi, sinon la somme de
 * ses enfants.
 */
@Service
public class ProjectSynthesisService {

	private final NamedParameterJdbcTemplate jdbc;
	private final ScopeGuard scopeGuard;

	public ProjectSynthesisService(JdbcTemplate jdbcTemplate, ScopeGuard scopeGuard) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
		this.scopeGuard = scopeGuard;
	}

	public record ActivityNode(UUID id, String code, String name, String status, boolean blocked, BigDecimal budget,
			BigDecimal spent, BigDecimal plannedQuantity, BigDecimal achievedQuantity, String unit, BigDecimal physicalRate) {
	}

	/** Un niveau de structure : axe, composante ou sous-composante. */
	public record Node(String level, UUID id, String code, String name, BigDecimal budget, BigDecimal spent,
			BigDecimal financialRate, BigDecimal physicalRate, int activities, int completed, List<Node> children,
			List<ActivityNode> items) {
	}

	public record SpendingPoint(LocalDate date, BigDecimal spent, BigDecimal received) {
	}

	/**
	 * Un document rattaché à une activité, et par elle à sa sous-composante et sa composante.
	 * {@code source} dit d'où vient le lien : ACTIVITE (rattaché directement), DEPENSE (devis
	 * d'une dépense de l'activité) ou REALISATION (pièce d'une déclaration d'avancement).
	 */
	public record DocumentLink(UUID id, String title, String category, java.time.Instant createdAt, UUID activityId,
			UUID subcomponentId, UUID componentId, String source) {
	}

	public record Synthesis(UUID projectId, String currency, BigDecimal budget, BigDecimal spent, BigDecimal received,
			BigDecimal financialRate, BigDecimal physicalRate, List<Node> axes, List<Node> components,
			List<SpendingPoint> timeline, List<DocumentLink> documents) {
	}

	@Transactional(readOnly = true)
	public Synthesis synthesis(AuthenticatedUser user, UUID projectId) {
		scopeGuard.requireProject(user.userId(), projectId);
		MapSqlParameterSource p = new MapSqlParameterSource("p", projectId);
		Map<String, Object> project = jdbc.queryForList("select budget_amount, currency from projects where id = :p", p).stream()
				.findFirst().orElseThrow(() -> new NotFoundException("Ressource introuvable."));
		String currency = project.get("currency") == null ? "XOF" : (String) project.get("currency");

		List<Map<String, Object>> activities = jdbc.queryForList("""
				select a.id, a.code, a.name, a.status, coalesce(a.blocked, false) as blocked, a.subcomponent_id,
				       coalesce(a.planned_budget_amount, 0) as budget, a.quantity, a.unit,
				       coalesce((select sum(pay.amount) from fin_expenses e join fin_payments pay on pay.expense_id = e.id
				                 where e.activity_id = a.id and e.status in ('PAID', 'CLOSED', 'SETTLED', 'DISBURSED', 'JUSTIFIED')), 0) as spent,
				       coalesce((select sum(g.quantity_completed) from activity_progress g
				                 where g.activity_id = a.id and g.status = 'VALIDATED'), 0) as achieved
				from project_activities a where a.project_id = :p order by a.code
				""", p);
		Map<UUID, List<ActivityNode>> bySub = new LinkedHashMap<>();
		List<ActivityNode> orphans = new ArrayList<>();
		for (Map<String, Object> row : activities) {
			BigDecimal planned = (BigDecimal) row.get("quantity");
			BigDecimal achieved = (BigDecimal) row.get("achieved");
			String status = (String) row.get("status");
			BigDecimal physical = isDone(status) ? hundred()
					: planned == null || planned.signum() == 0 ? BigDecimal.ZERO : rate(achieved, planned);
			ActivityNode node = new ActivityNode((UUID) row.get("id"), (String) row.get("code"), (String) row.get("name"), status,
					(Boolean) row.get("blocked"), (BigDecimal) row.get("budget"), (BigDecimal) row.get("spent"), planned, achieved,
					(String) row.get("unit"), physical);
			UUID sub = (UUID) row.get("subcomponent_id");
			if (sub == null) orphans.add(node); else bySub.computeIfAbsent(sub, k -> new ArrayList<>()).add(node);
		}

		List<Map<String, Object>> subs = jdbc.queryForList("""
				select s.id, s.code, s.name, s.budget, s.component_id from project_subcomponents s
				join project_components c on c.id = s.component_id where c.project_id = :p order by c.sort_order, s.sort_order, s.code
				""", p);
		Map<UUID, List<Node>> subsByComponent = new LinkedHashMap<>();
		for (Map<String, Object> row : subs) {
			List<ActivityNode> items = bySub.getOrDefault((UUID) row.get("id"), List.of());
			subsByComponent.computeIfAbsent((UUID) row.get("component_id"), k -> new ArrayList<>())
					.add(node("SUBCOMPONENT", row, List.of(), items));
		}

		List<Map<String, Object>> comps = jdbc.queryForList("""
				select c.id, c.code, c.name, c.budget, c.axis_id from project_components c where c.project_id = :p order by c.sort_order, c.code
				""", p);
		List<Node> components = new ArrayList<>();
		Map<UUID, List<Node>> componentsByAxis = new LinkedHashMap<>();
		for (Map<String, Object> row : comps) {
			Node component = node("COMPONENT", row, subsByComponent.getOrDefault((UUID) row.get("id"), List.of()), List.of());
			components.add(component);
			UUID axis = (UUID) row.get("axis_id");
			if (axis != null) componentsByAxis.computeIfAbsent(axis, k -> new ArrayList<>()).add(component);
		}
		if (!orphans.isEmpty()) {
			Map<String, Object> other = new LinkedHashMap<>();
			other.put("id", null); other.put("code", "—"); other.put("name", "Activités sans composante"); other.put("budget", null);
			components.add(node("COMPONENT", other, List.of(), orphans));
		}

		List<Node> axes = new ArrayList<>();
		for (Map<String, Object> row : jdbc.queryForList(
				"select id, code, name, null::numeric as budget from project_axes where project_id = :p order by sort_order, code", p)) {
			axes.add(node("AXIS", row, componentsByAxis.getOrDefault((UUID) row.get("id"), List.of()), List.of()));
		}

		BigDecimal budget = project.get("budget_amount") == null
				? components.stream().map(Node::budget).reduce(BigDecimal.ZERO, BigDecimal::add)
				: (BigDecimal) project.get("budget_amount");
		BigDecimal spent = components.stream().map(Node::spent).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal received = jdbc.queryForObject("""
				select coalesce(sum(t.received_amount), 0) from fin_donor_tranches t
				join fin_donor_agreements g on g.id = t.agreement_id where g.project_id = :p
				""", p, BigDecimal.class);
		BigDecimal physical = weighted(components);

		return new Synthesis(projectId, currency, budget, spent, received, rate(spent, budget), physical, axes, components,
				timeline(projectId), documents(p));
	}

	/**
	 * Documents du projet reliés à une activité. Seuls les documents de niveau projet
	 * (PROJECT, PUBLIC_PROJECT) sont listés : les pièces confidentielles restent dans le module Documents,
	 * qui applique les droits de lecture sensibles.
	 */
	private List<DocumentLink> documents(MapSqlParameterSource p) {
		return jdbc.query("""
				with links as (
				  select d.id as doc_id, d.related_entity_id as activity_id, 'ACTIVITE' as source
				  from documents d where d.project_id = :p and d.related_entity_id is not null
				  union
				  select q.v::uuid, e.activity_id, 'DEPENSE'
				  from fin_expenses e cross join lateral jsonb_array_elements_text(e.quote_document_ids::jsonb) q(v)
				  where e.project_id = :p and e.activity_id is not null
				  union
				  select q.v::uuid, r.activity_id, 'REALISATION'
				  from activity_progress r
				  cross join lateral jsonb_array_elements_text(coalesce(r.evidence_document_ids, '[]'::jsonb)) q(v)
				  where r.project_id = :p
				)
				select distinct on (d.id, a.id) d.id, d.title, d.category, d.created_at, a.id as activity_id,
				       a.subcomponent_id, s.component_id, l.source
				from links l
				join documents d on d.id = l.doc_id
				join project_activities a on a.id = l.activity_id and a.project_id = :p
				join project_subcomponents s on s.id = a.subcomponent_id
				where d.project_id = :p and d.status = 'ACTIVE' and d.confidentiality in ('PROJECT', 'PUBLIC_PROJECT')
				order by d.id, a.id
				""", p, (rs, i) -> new DocumentLink(rs.getObject("id", UUID.class), rs.getString("title"),
				rs.getString("category"), rs.getTimestamp("created_at").toInstant(),
				rs.getObject("activity_id", UUID.class), rs.getObject("subcomponent_id", UUID.class),
				rs.getObject("component_id", UUID.class), rs.getString("source")));
	}

	/** Depenses payees et fonds recus, cumules jour par jour. */
	private List<SpendingPoint> timeline(UUID projectId) {
		List<Map<String, Object>> rows = jdbc.queryForList("""
				select d, sum(spent) as spent, sum(received) as received from (
				  select pay.paid_at as d, pay.amount as spent, 0 as received from fin_payments pay
				  join fin_expenses e on e.id = pay.expense_id where e.project_id = :p
				  union all
				  select t.received_at, 0, t.received_amount from fin_donor_tranches t
				  join fin_donor_agreements g on g.id = t.agreement_id where g.project_id = :p and t.received_at is not null
				) x group by d order by d
				""", new MapSqlParameterSource("p", projectId));
		List<SpendingPoint> points = new ArrayList<>();
		BigDecimal spent = BigDecimal.ZERO;
		BigDecimal received = BigDecimal.ZERO;
		for (Map<String, Object> row : rows) {
			spent = spent.add((BigDecimal) row.get("spent"));
			received = received.add((BigDecimal) row.get("received"));
			points.add(new SpendingPoint(((java.sql.Date) row.get("d")).toLocalDate(), spent, received));
		}
		return points;
	}

	private static Node node(String level, Map<String, Object> row, List<Node> children, List<ActivityNode> items) {
		BigDecimal childBudget = children.stream().map(Node::budget).reduce(BigDecimal.ZERO, BigDecimal::add)
				.add(items.stream().map(ActivityNode::budget).reduce(BigDecimal.ZERO, BigDecimal::add));
		BigDecimal own = (BigDecimal) row.get("budget");
		BigDecimal budget = own != null && own.signum() > 0 ? own : childBudget;
		BigDecimal spent = children.stream().map(Node::spent).reduce(BigDecimal.ZERO, BigDecimal::add)
				.add(items.stream().map(ActivityNode::spent).reduce(BigDecimal.ZERO, BigDecimal::add));
		int count = children.stream().mapToInt(Node::activities).sum() + items.size();
		int done = children.stream().mapToInt(Node::completed).sum() + (int) items.stream().filter(a -> isDone(a.status())).count();
		BigDecimal physical = children.isEmpty() ? weightedItems(items) : weighted(children);
		return new Node(level, (UUID) row.get("id"), (String) row.get("code"), (String) row.get("name"), budget, spent,
				rate(spent, budget), physical, count, done, children, items);
	}

	/** Avancement physique pondere par le budget (a defaut, moyenne simple). */
	private static BigDecimal weighted(List<Node> nodes) {
		BigDecimal weight = nodes.stream().filter(n -> n.activities() > 0).map(Node::budget).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (weight.signum() > 0) {
			return nodes.stream().filter(n -> n.activities() > 0).map(n -> n.physicalRate().multiply(n.budget()))
					.reduce(BigDecimal.ZERO, BigDecimal::add).divide(weight, 1, RoundingMode.HALF_UP);
		}
		List<Node> counted = nodes.stream().filter(n -> n.activities() > 0).toList();
		return counted.isEmpty() ? BigDecimal.ZERO : counted.stream().map(Node::physicalRate).reduce(BigDecimal.ZERO, BigDecimal::add)
				.divide(BigDecimal.valueOf(counted.size()), 1, RoundingMode.HALF_UP);
	}

	private static BigDecimal weightedItems(List<ActivityNode> items) {
		if (items.isEmpty()) return BigDecimal.ZERO;
		BigDecimal weight = items.stream().map(ActivityNode::budget).reduce(BigDecimal.ZERO, BigDecimal::add);
		if (weight.signum() > 0) {
			return items.stream().map(a -> a.physicalRate().multiply(a.budget())).reduce(BigDecimal.ZERO, BigDecimal::add)
					.divide(weight, 1, RoundingMode.HALF_UP);
		}
		return items.stream().map(ActivityNode::physicalRate).reduce(BigDecimal.ZERO, BigDecimal::add)
				.divide(BigDecimal.valueOf(items.size()), 1, RoundingMode.HALF_UP);
	}

	private static boolean isDone(String status) {
		return status != null && status.equals("ACHEVEE");
	}

	private static BigDecimal rate(BigDecimal part, BigDecimal whole) {
		if (part == null || whole == null || whole.signum() == 0) return BigDecimal.ZERO;
		return part.multiply(BigDecimal.valueOf(100)).divide(whole, 1, RoundingMode.HALF_UP);
	}

	private static BigDecimal hundred() {
		return BigDecimal.valueOf(100);
	}
}
