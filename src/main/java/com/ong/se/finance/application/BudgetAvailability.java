// Disponible d'une ligne budgetaire (M11, specification 4.4).
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * <pre>
 * engage     = bons de commande signes non encore liquides
 *            + petites depenses validees non encore decaissees
 *            + avances validees, versees ou justifiees non encore controlees
 * paye       = charges (classes 2 et 6) des ecritures validees imputees sur la ligne
 * en_attente = demandes soumises, imputees ou controlees, pas encore engagees
 * disponible = budget - engage - paye - en_attente
 * </pre>
 * Calcule a la demande, jamais stocke en double. Une depense peut etre exclue du calcul
 * (celle que l'on controle, pour ne pas la compter deux fois).
 */
@Component
public class BudgetAvailability {

	/** Etat d'une ligne, dans sa devise. */
	public record LineExecution(UUID budgetLineId, UUID projectId, String code, String label, String currency,
			BigDecimal budget, BigDecimal committed, BigDecimal paid, BigDecimal pending, BigDecimal available,
			BigDecimal rate) {
	}

	private static final String SQL = """
			select b.id, b.project_id, b.code, b.label, b.currency, coalesce(b.planned_amount, 0) as budget,
			       coalesce((select sum(coalesce(e.amount, e.estimated_amount)) from fin_expenses e
			                 where e.budget_line_id = b.id and (cast(:exclude as uuid) is null or e.id <> cast(:exclude as uuid))
			                   and ((e.kind = 'PURCHASE_ORDER' and e.status in ('COMMITTED', 'ENDORSED', 'VALIDATED', 'DELIVERED'))
			                     or (e.kind = 'PETTY' and e.status = 'VALIDATED')
			                     or (e.kind = 'ADVANCE' and e.status in ('VALIDATED', 'DISBURSED', 'JUSTIFIED')))), 0) as committed,
			       coalesce((select sum(l.debit - l.credit) from fin_journal_lines l
			                 join fin_journal_entries je on je.id = l.entry_id
			                 join fin_accounts a on a.id = l.account_id
			                 where l.budget_line_id = b.id and je.status = 'POSTED' and a.account_class in (2, 6)), 0) as paid,
			       coalesce((select sum(coalesce(e.amount, e.estimated_amount)) from fin_expenses e
			                 where e.budget_line_id = b.id and (cast(:exclude as uuid) is null or e.id <> cast(:exclude as uuid))
			                   and e.status in ('SUBMITTED', 'IMPUTED', 'CHECKED')), 0) as pending
			from budget_lines b
			""";

	private final NamedParameterJdbcTemplate jdbc;

	public BudgetAvailability(JdbcTemplate jdbcTemplate) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
	}

	public LineExecution line(UUID budgetLineId, UUID excludeExpenseId) {
		List<LineExecution> rows = query(SQL + " where b.id = :line", new MapSqlParameterSource()
				.addValue("line", budgetLineId)
				.addValue("exclude", excludeExpenseId, java.sql.Types.OTHER));
		return rows.isEmpty() ? null : rows.get(0);
	}

	public List<LineExecution> project(UUID projectId) {
		return query(SQL + " where b.project_id = :project order by b.code", new MapSqlParameterSource()
				.addValue("project", projectId)
				.addValue("exclude", null, java.sql.Types.OTHER));
	}

	private List<LineExecution> query(String sql, MapSqlParameterSource params) {
		return jdbc.query(sql, params, (row, index) -> {
			BigDecimal budget = row.getBigDecimal("budget");
			BigDecimal committed = row.getBigDecimal("committed");
			BigDecimal paid = row.getBigDecimal("paid");
			BigDecimal pending = row.getBigDecimal("pending");
			BigDecimal available = budget.subtract(committed).subtract(paid).subtract(pending);
			BigDecimal rate = budget.signum() == 0 ? BigDecimal.ZERO
					: committed.add(paid).multiply(BigDecimal.valueOf(100)).divide(budget, 1, java.math.RoundingMode.HALF_UP);
			return new LineExecution(row.getObject("id", UUID.class), row.getObject("project_id", UUID.class),
					row.getString("code"), row.getString("label"), row.getString("currency"), budget, committed, paid,
					pending, available, rate);
		});
	}
}
