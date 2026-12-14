// Etats comptables M11 (lot 1) : grand livre et balance, par devise.
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.finance.api.dto.AccountingDtos.LedgerAccount;
import com.ong.se.finance.api.dto.AccountingDtos.LedgerMovement;
import com.ong.se.finance.api.dto.AccountingDtos.TrialBalance;
import com.ong.se.finance.api.dto.AccountingDtos.TrialBalanceRow;
import com.ong.se.finance.api.dto.AccountingDtos.TrialBalanceTotal;
import com.ong.se.identity.infrastructure.persistence.UserRepository;

/**
 * Seules les ecritures validees (POSTED) comptent. Chaque etat est ventile par devise : deux
 * devises ne sont jamais additionnees (R9). Une portee restreinte a des projets ne voit que
 * les lignes imputees sur ses projets ; un projet demande filtre de la meme facon.
 */
@Service
public class LedgerService {

	private static final int MAX_MOVEMENTS = 5000;

	private final NamedParameterJdbcTemplate jdbc;
	private final UserRepository userRepository;
	private final ScopeGuard scopeGuard;

	public LedgerService(JdbcTemplate jdbcTemplate, UserRepository userRepository, ScopeGuard scopeGuard) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
		this.userRepository = userRepository;
		this.scopeGuard = scopeGuard;
	}

	// -------------------------------------------------------------------------
	// Grand livre
	// -------------------------------------------------------------------------

	/**
	 * Mouvements des comptes dont le numero commence par {@code accountPrefix} (ex. "6" pour
	 * toutes les charges, "521" pour la banque), avec solde d'ouverture et solde cumule.
	 */
	@Transactional(readOnly = true)
	public List<LedgerAccount> generalLedger(AuthenticatedUser actor, String accountPrefix, LocalDate from,
			LocalDate to, UUID projectId) {
		if (accountPrefix == null || !accountPrefix.trim().matches("[1-9][0-9]{0,19}")) {
			throw new ValidationException("accountNumber", "numéro ou début de numéro de compte requis");
		}
		Scope scope = scope(actor, from, to, projectId);
		MapSqlParameterSource params = scope.params().addValue("prefix", accountPrefix.trim() + "%");

		Map<String, BigDecimal> openings = new LinkedHashMap<>();
		jdbc.query("""
				select a.number, e.currency, sum(l.debit - l.credit) as net
				from fin_journal_lines l
				join fin_journal_entries e on e.id = l.entry_id
				join fin_accounts a on a.id = l.account_id
				where e.organization_id = :org and e.status = 'POSTED' and a.number like :prefix
				  and e.entry_date < :from
				""" + scope.lineFilter() + """
				group by a.number, e.currency
				""", params, row -> {
			openings.put(row.getString("number") + "|" + row.getString("currency"), row.getBigDecimal("net"));
		});

		Map<String, LedgerBuilder> accounts = new LinkedHashMap<>();
		jdbc.query("""
				select a.number, a.label as account_label, e.currency, e.id as entry_id, e.number as entry_number,
				       e.entry_date, j.code as journal_code, coalesce(l.label, e.label) as label,
				       l.debit, l.credit, l.project_id
				from fin_journal_lines l
				join fin_journal_entries e on e.id = l.entry_id
				join fin_journals j on j.id = e.journal_id
				join fin_accounts a on a.id = l.account_id
				where e.organization_id = :org and e.status = 'POSTED' and a.number like :prefix
				  and e.entry_date between :from and :to
				""" + scope.lineFilter() + """
				order by a.number, e.currency, e.entry_date, e.number, l.line_no
				limit :limit
				""", params.addValue("limit", MAX_MOVEMENTS), row -> {
			String number = row.getString("number");
			String accountLabel = row.getString("account_label");
			String currency = row.getString("currency");
			String key = number + "|" + currency;
			LedgerBuilder builder = accounts.computeIfAbsent(key, k -> new LedgerBuilder(number, accountLabel,
					currency, openings.getOrDefault(k, BigDecimal.ZERO)));
			builder.add(row.getObject("entry_id", UUID.class), row.getString("entry_number"),
					row.getDate("entry_date").toLocalDate(), row.getString("journal_code"), row.getString("label"),
					row.getBigDecimal("debit"), row.getBigDecimal("credit"), row.getObject("project_id", UUID.class));
		});

		// Comptes sans mouvement dans la periode mais avec un solde d'ouverture.
		openings.forEach((key, net) -> {
			if (accounts.containsKey(key) || net.signum() == 0) return;
			String[] parts = key.split("\\|");
			accounts.put(key, new LedgerBuilder(parts[0], labelOf(scope.org(), parts[0]), parts[1], net));
		});

		return accounts.values().stream().map(LedgerBuilder::build)
				.sorted((a, b) -> (a.accountNumber() + a.currency()).compareTo(b.accountNumber() + b.currency()))
				.toList();
	}

	// -------------------------------------------------------------------------
	// Balance
	// -------------------------------------------------------------------------

	@Transactional(readOnly = true)
	public TrialBalance trialBalance(AuthenticatedUser actor, LocalDate from, LocalDate to, UUID projectId) {
		Scope scope = scope(actor, from, to, projectId);

		List<TrialBalanceRow> rows = jdbc.query("""
				select a.number, a.label, a.account_class, e.currency,
				       coalesce(sum(case when e.entry_date < :from then l.debit - l.credit end), 0) as opening_net,
				       coalesce(sum(case when e.entry_date >= :from then l.debit end), 0) as period_debit,
				       coalesce(sum(case when e.entry_date >= :from then l.credit end), 0) as period_credit
				from fin_journal_lines l
				join fin_journal_entries e on e.id = l.entry_id
				join fin_accounts a on a.id = l.account_id
				where e.organization_id = :org and e.status = 'POSTED' and e.entry_date <= :to
				""" + scope.lineFilter() + """
				group by a.number, a.label, a.account_class, e.currency
				order by a.number, e.currency
				""", scope.params(), (row, index) -> {
			BigDecimal opening = row.getBigDecimal("opening_net");
			BigDecimal debit = row.getBigDecimal("period_debit");
			BigDecimal credit = row.getBigDecimal("period_credit");
			BigDecimal closing = opening.add(debit).subtract(credit);
			return new TrialBalanceRow(row.getString("number"), row.getString("label"), row.getInt("account_class"),
					row.getString("currency"), positive(opening), positive(opening.negate()), debit, credit,
					positive(closing), positive(closing.negate()));
		});

		Map<String, BigDecimal[]> sums = new LinkedHashMap<>();
		for (TrialBalanceRow row : rows) {
			BigDecimal[] total = sums.computeIfAbsent(row.currency(), c -> zeros(6));
			total[0] = total[0].add(row.openingDebit());
			total[1] = total[1].add(row.openingCredit());
			total[2] = total[2].add(row.periodDebit());
			total[3] = total[3].add(row.periodCredit());
			total[4] = total[4].add(row.closingDebit());
			total[5] = total[5].add(row.closingCredit());
		}
		List<TrialBalanceTotal> totals = new ArrayList<>();
		sums.forEach((currency, t) -> totals.add(new TrialBalanceTotal(currency, t[0], t[1], t[2], t[3], t[4], t[5])));

		return new TrialBalance(scope.from(), scope.to(), projectId, rows, totals);
	}

	// -------------------------------------------------------------------------
	// Perimetre
	// -------------------------------------------------------------------------

	private record Scope(UUID org, LocalDate from, LocalDate to, Set<UUID> projects, MapSqlParameterSource params) {

		/** Filtre des lignes par projet, ajoute apres la clause where. */
		String lineFilter() {
			if (projects == null) return "\n";
			return projects.isEmpty() ? " and false\n" : " and l.project_id in (:projects)\n";
		}
	}

	private Scope scope(AuthenticatedUser actor, LocalDate from, LocalDate to, UUID projectId) {
		UUID org = userRepository.findById(actor.userId())
				.filter(user -> user.getOrganization() != null)
				.map(user -> user.getOrganization().getId())
				.orElseThrow(() -> new NotFoundException("Ressource introuvable."));

		LocalDate end = to == null ? LocalDate.now() : to;
		LocalDate start = from == null ? LocalDate.of(end.getYear(), 1, 1) : from;
		if (start.isAfter(end)) throw new ValidationException("from", "doit précéder la date de fin");

		Set<UUID> projects = null;
		if (projectId != null) {
			scopeGuard.requireProject(actor.userId(), projectId);
			projects = Set.of(projectId);
		} else {
			Optional<Set<UUID>> restriction = scopeGuard.projectRestriction(actor.userId());
			if (restriction.isPresent()) projects = restriction.get();
		}

		MapSqlParameterSource params = new MapSqlParameterSource()
				.addValue("org", org)
				.addValue("from", Date.valueOf(start))
				.addValue("to", Date.valueOf(end));
		if (projects != null && !projects.isEmpty()) params.addValue("projects", projects);
		return new Scope(org, start, end, projects, params);
	}

	private String labelOf(UUID org, String number) {
		List<String> labels = jdbc.queryForList(
				"select label from fin_accounts where organization_id = :org and number = :number",
				new MapSqlParameterSource().addValue("org", org).addValue("number", number), String.class);
		return labels.isEmpty() ? "" : labels.get(0);
	}

	// -------------------------------------------------------------------------
	// Outils
	// -------------------------------------------------------------------------

	private static BigDecimal positive(BigDecimal value) {
		return value.signum() > 0 ? value : BigDecimal.ZERO.setScale(2);
	}

	private static BigDecimal[] zeros(int size) {
		BigDecimal[] values = new BigDecimal[size];
		java.util.Arrays.fill(values, BigDecimal.ZERO.setScale(2));
		return values;
	}

	/** Construit un compte du grand livre en cumulant le solde mouvement apres mouvement. */
	private static final class LedgerBuilder {

		private final String number;
		private final String label;
		private final String currency;
		private final BigDecimal opening;
		private final List<LedgerMovement> movements = new ArrayList<>();
		private BigDecimal balance;
		private BigDecimal debit = BigDecimal.ZERO;
		private BigDecimal credit = BigDecimal.ZERO;

		LedgerBuilder(String number, String label, String currency, BigDecimal opening) {
			this.number = number;
			this.label = label;
			this.currency = currency;
			this.opening = opening;
			this.balance = opening;
		}

		void add(UUID entryId, String entryNumber, LocalDate date, String journal, String text, BigDecimal lineDebit,
				BigDecimal lineCredit, UUID projectId) {
			debit = debit.add(lineDebit);
			credit = credit.add(lineCredit);
			balance = balance.add(lineDebit).subtract(lineCredit);
			movements.add(new LedgerMovement(entryId, entryNumber, date, journal, text, lineDebit, lineCredit, balance,
					projectId));
		}

		LedgerAccount build() {
			return new LedgerAccount(number, label, currency, opening, debit, credit, balance, movements);
		}
	}
}
