// Cloture M11 (lot 5) : immobilisations, amortissements, cloture annuelle, etats, export.
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.sql.Date;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.finance.api.dto.ClosingDtos.AssetRequest;
import com.ong.se.finance.api.dto.ClosingDtos.AssetView;
import com.ong.se.finance.api.dto.ClosingDtos.DepreciationResult;
import com.ong.se.finance.api.dto.ClosingDtos.FiscalYearView;
import com.ong.se.finance.api.dto.ClosingDtos.StatementLine;
import com.ong.se.finance.api.dto.ClosingDtos.Statements;
import com.ong.se.finance.application.PostingService.Posting;
import com.ong.se.finance.domain.FinAccount;
import com.ong.se.finance.domain.FinJournal;
import com.ong.se.finance.domain.FiscalPeriod;
import com.ong.se.finance.domain.JournalEntry;
import com.ong.se.finance.infrastructure.FinAccountRepository;
import com.ong.se.finance.infrastructure.FinJournalRepository;
import com.ong.se.finance.infrastructure.FiscalPeriodRepository;
import com.ong.se.finance.infrastructure.JournalEntryRepository;

import tools.jackson.databind.ObjectMapper;

/**
 * <ul>
 * <li>Immobilisation : compte de classe 2, amortie lineairement sur sa duree, au prorata des
 * mois de l'annee ; dotation D 681 / C 28x au 31 decembre, une seule fois par an.</li>
 * <li>Cloture annuelle : mois de janvier a novembre clotures, aucun brouillon ; ecriture de
 * resultat (les charges et produits de l'annee soldes contre 130) au 31 decembre, par devise ;
 * decembre est ensuite cloture. Pas d'ecriture d'a-nouveaux : la balance et le grand livre
 * calculent les soldes d'ouverture sur tout l'historique, une ecriture AN les doublerait.</li>
 * <li>Etats : bilan et compte de resultat regroupes par compte a deux chiffres.</li>
 * <li>Export : toutes les lignes d'ecriture validees, en CSV (separateur « ; »).</li>
 * </ul>
 * Montages a valider par l'expert-comptable (specification, lot 5).
 */
@Service
public class ClosingService {

	private static final String NOT_FOUND = "Ressource introuvable.";

	private final NamedParameterJdbcTemplate jdbc;
	private final TreasuryService treasury;
	private final PostingService posting;
	private final FinAccountRepository accountRepository;
	private final FinJournalRepository journalRepository;
	private final FiscalPeriodRepository periodRepository;
	private final JournalEntryRepository entryRepository;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;
	private final ObjectMapper objectMapper;

	public ClosingService(JdbcTemplate jdbcTemplate, TreasuryService treasury, PostingService posting,
			FinAccountRepository accountRepository, FinJournalRepository journalRepository,
			FiscalPeriodRepository periodRepository, JournalEntryRepository entryRepository, ScopeGuard scopeGuard,
			AuditService auditService, ObjectMapper objectMapper) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
		this.treasury = treasury;
		this.posting = posting;
		this.accountRepository = accountRepository;
		this.journalRepository = journalRepository;
		this.periodRepository = periodRepository;
		this.entryRepository = entryRepository;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
		this.objectMapper = objectMapper;
	}

	// =========================================================================
	// Immobilisations
	// =========================================================================

	@Transactional(readOnly = true)
	public List<AssetView> assets(AuthenticatedUser user) {
		UUID org = treasury.organizationOf(user);
		return jdbc.queryForList("select id from fin_assets where organization_id = :org and active order by acquisition_date",
				new MapSqlParameterSource("org", org), UUID.class).stream().map(this::assetView).toList();
	}

	@Transactional
	public AssetView createAsset(AuthenticatedUser user, AssetRequest request, String ip, String ua) {
		UUID org = treasury.organizationOf(user);
		if (request.projectId() != null) scopeGuard.requireProject(user.userId(), request.projectId());
		FinAccount account = posting.account(org, request.accountNumber().trim());
		if (account.getAccountClass() != 2 || account.getNumber().startsWith("28")) {
			throw new ValidationException("accountNumber", "compte d'immobilisation (classe 2, hors 28) attendu");
		}
		if (request.acquisitionValue().signum() <= 0) throw new ValidationException("acquisitionValue", "montant strictement positif requis");
		if (request.usefulLifeMonths() < 1 || request.usefulLifeMonths() > 600) throw new ValidationException("usefulLifeMonths", "entre 1 et 600 mois");

		FinAccount depreciation = depreciationAccount(org, account);
		FinAccount expense = posting.account(org, "681");
		UUID id = UUID.randomUUID();
		String currency = request.currency() == null || request.currency().isBlank() ? "XOF" : request.currency().trim().toUpperCase(Locale.ROOT);
		jdbc.update("""
				insert into fin_assets (id, organization_id, project_id, label, account_id, depreciation_account_id, expense_account_id,
				acquisition_date, acquisition_value, currency, useful_life_months, created_by)
				values (:id, :org, :p, :label, :a, :d, :e, :date, :value, :currency, :life, :user)
				""", new MapSqlParameterSource().addValue("id", id).addValue("org", org).addValue("p", request.projectId())
				.addValue("label", request.label().trim()).addValue("a", account.getId()).addValue("d", depreciation.getId())
				.addValue("e", expense.getId()).addValue("date", Date.valueOf(request.acquisitionDate()))
				.addValue("value", request.acquisitionValue()).addValue("currency", currency)
				.addValue("life", request.usefulLifeMonths()).addValue("user", user.userId()));
		audit(user, "ASSET_CREATED", "Asset", id.toString(), ip, ua);
		return assetView(id);
	}

	/** Dotations de l'annee pour toutes les immobilisations : D 681 / C 28x au 31 decembre. */
	@Transactional
	public DepreciationResult depreciate(AuthenticatedUser user, int year, String ip, String ua) {
		UUID org = treasury.organizationOf(user);
		FinJournal journal = posting.journal(org, "OD");
		LocalDate yearEnd = LocalDate.of(year, 12, 31);
		BigDecimal total = BigDecimal.ZERO;
		List<String> numbers = new ArrayList<>();
		int count = 0;

		for (Map<String, Object> asset : jdbc.queryForList("""
				select * from fin_assets a where a.organization_id = :org and a.active and a.acquisition_date <= :end
				  and not exists (select 1 from fin_asset_depreciations d where d.asset_id = a.id and d.year = :year)
				""", new MapSqlParameterSource().addValue("org", org).addValue("end", Date.valueOf(yearEnd)).addValue("year", year))) {
			UUID id = (UUID) asset.get("id");
			BigDecimal value = (BigDecimal) asset.get("acquisition_value");
			int life = (Integer) asset.get("useful_life_months");
			LocalDate acquired = ((java.sql.Date) asset.get("acquisition_date")).toLocalDate();
			BigDecimal already = depreciated(id);
			BigDecimal remaining = value.subtract(already);
			if (remaining.signum() <= 0) continue;

			LocalDate from = acquired.isAfter(LocalDate.of(year, 1, 1)) ? acquired.withDayOfMonth(1) : LocalDate.of(year, 1, 1);
			long months = ChronoUnit.MONTHS.between(from, yearEnd.plusDays(1));
			BigDecimal amount = value.multiply(BigDecimal.valueOf(months)).divide(BigDecimal.valueOf(life), 2, RoundingMode.HALF_UP).min(remaining);
			if (amount.signum() <= 0) continue;

			String label = "Dotation " + year + " : " + asset.get("label");
			UUID project = (UUID) asset.get("project_id");
			JournalEntry entry = posting.post(org, journal, yearEnd, label, (String) asset.get("currency"), "DEPRECIATION", id, user.userId(), List.of(
					Posting.debit(accountRepository.findById((UUID) asset.get("expense_account_id")).orElseThrow(), amount, label, project, null),
					Posting.credit(accountRepository.findById((UUID) asset.get("depreciation_account_id")).orElseThrow(), amount, label, project, null)));
			jdbc.update("insert into fin_asset_depreciations (asset_id, year, amount, entry_id) values (:a, :y, :amount, :e)",
					new MapSqlParameterSource().addValue("a", id).addValue("y", year).addValue("amount", amount).addValue("e", entry.getId()));
			total = total.add(amount);
			numbers.add(entry.getNumber());
			count++;
		}
		audit(user, "DEPRECIATION_POSTED", "FiscalYear", String.valueOf(year), ip, ua);
		return new DepreciationResult(year, count, total, numbers);
	}

	// =========================================================================
	// Cloture annuelle
	// =========================================================================

	@Transactional(readOnly = true)
	public List<FiscalYearView> fiscalYears(AuthenticatedUser user) {
		UUID org = treasury.organizationOf(user);
		return jdbc.query("select * from fin_fiscal_years where organization_id = :org order by year desc", new MapSqlParameterSource("org", org),
				(row, i) -> new FiscalYearView(row.getInt("year"), row.getString("status"), row.getObject("closed_by", UUID.class),
						row.getTimestamp("closed_at").toInstant(), row.getString("result_json")));
	}

	@Transactional
	public FiscalYearView closeYear(AuthenticatedUser user, int year, String ip, String ua) {
		UUID org = treasury.organizationOf(user);
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("org", org).addValue("year", year)
				.addValue("start", Date.valueOf(LocalDate.of(year, 1, 1))).addValue("end", Date.valueOf(LocalDate.of(year, 12, 31)));
		Integer closed = jdbc.queryForObject("select count(*) from fin_fiscal_years where organization_id = :org and year = :year", params, Integer.class);
		if (closed != null && closed > 0) throw new ConflictException("L'exercice " + year + " est déjà clôturé.");
		long drafts = entryRepository.countDrafts(org, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
		if (drafts > 0) throw new ConflictException(drafts + " écriture(s) en brouillon dans l'exercice : validez-les ou supprimez-les.");
		// Un mois sans ecriture n'a pas de periode : seul un mois ouvert bloque.
		Integer openMonths = jdbc.queryForObject("""
				select count(*) from fin_fiscal_periods where organization_id = :org and year = :year and month < 12 and status = 'OPEN'
				""", params, Integer.class);
		if (openMonths != null && openMonths > 0) throw new ConflictException("Clôturez d'abord les mois de janvier à novembre " + year + ".");

		FinJournal od = posting.journal(org, "OD");
		FinAccount result = posting.account(org, "130");
		Map<String, BigDecimal> results = new LinkedHashMap<>();

		for (String currency : jdbc.queryForList("""
				select distinct e.currency from fin_journal_entries e where e.organization_id = :org and e.status = 'POSTED' and e.entry_date <= :end
				""", params, String.class)) {
			params.addValue("currency", currency);
			// 1. Resultat : charges (6) et produits (7) de l'annee soldes contre 130.
			List<Posting> lines = new ArrayList<>();
			BigDecimal net = BigDecimal.ZERO;
			for (Map<String, Object> row : jdbc.queryForList("""
					select l.account_id, sum(l.debit - l.credit) as balance from fin_journal_lines l
					join fin_journal_entries e on e.id = l.entry_id join fin_accounts a on a.id = l.account_id
					where e.organization_id = :org and e.status = 'POSTED' and e.currency = :currency
					  and e.entry_date between :start and :end and a.account_class in (6, 7)
					group by l.account_id having sum(l.debit - l.credit) <> 0
					""", params)) {
				BigDecimal balance = (BigDecimal) row.get("balance");
				FinAccount account = accountRepository.findById((UUID) row.get("account_id")).orElseThrow();
				lines.add(balance.signum() > 0 ? Posting.credit(account, balance, "Solde de clôture", null, null)
						: Posting.debit(account, balance.negate(), "Solde de clôture", null, null));
				net = net.add(balance);
			}
			// net > 0 : charges > produits, deficit (debit 130) ; net < 0 : excedent (credit 130).
			if (!lines.isEmpty()) {
				lines.add(net.signum() > 0 ? Posting.debit(result, net, "Résultat " + year, null, null)
						: Posting.credit(result, net.negate(), "Résultat " + year, null, null));
				posting.post(org, od, LocalDate.of(year, 12, 31), "Résultat de l'exercice " + year, currency, "YEAR_CLOSING", null, user.userId(), lines);
			}
			results.put(currency, net.negate());
		}

		// 2. Decembre cloture, exercice verrouille.
		FiscalPeriod december = periodRepository.findByOrganizationIdAndYearAndMonth(org, (short) year, (short) 12)
				.orElseGet(() -> periodRepository.save(new FiscalPeriod(org, year, 12)));
		if (december.isOpen()) {
			december.close(user.userId());
			periodRepository.save(december);
		}
		jdbc.update("insert into fin_fiscal_years (organization_id, year, closed_by, result_json) values (:org, :year, :user, :json)",
				params.addValue("user", user.userId()).addValue("json", objectMapper.writeValueAsString(results)));
		audit(user, "FISCAL_YEAR_CLOSED", "FiscalYear", String.valueOf(year), ip, ua);
		return fiscalYears(user).stream().filter(item -> item.year() == year).findFirst().orElseThrow();
	}

	// =========================================================================
	// Etats de synthese
	// =========================================================================

	@Transactional(readOnly = true)
	public Statements statements(AuthenticatedUser user, int year, String currency) {
		UUID org = treasury.organizationOf(user);
		String cur = currency == null || currency.isBlank() ? "XOF" : currency.trim().toUpperCase(Locale.ROOT);
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("org", org).addValue("currency", cur)
				.addValue("start", Date.valueOf(LocalDate.of(year, 1, 1))).addValue("end", Date.valueOf(LocalDate.of(year, 12, 31)));
		Integer closedCount = jdbc.queryForObject("select count(*) from fin_fiscal_years where organization_id = :org and year = :year", params.addValue("year", year), Integer.class);
		boolean closed = closedCount != null && closedCount > 0;

		// Compte de resultat de l'annee (hors ecriture de cloture, qui solde ces comptes).
		List<StatementLine> charges = new ArrayList<>();
		List<StatementLine> resources = new ArrayList<>();
		for (Map<String, Object> row : jdbc.queryForList("""
				select substr(a.number, 1, 2) as grp, min(a.account_class) as cls, sum(l.debit - l.credit) as balance
				from fin_journal_lines l join fin_journal_entries e on e.id = l.entry_id join fin_accounts a on a.id = l.account_id
				where e.organization_id = :org and e.status = 'POSTED' and e.currency = :currency
				  and coalesce(e.source_type, '') <> 'YEAR_CLOSING'
				  and e.entry_date between :start and :end and a.account_class in (6, 7)
				group by substr(a.number, 1, 2) order by 1
				""", params)) {
			BigDecimal balance = (BigDecimal) row.get("balance");
			String group = (String) row.get("grp");
			if (((Number) row.get("cls")).intValue() == 6) charges.add(new StatementLine(group, groupLabel(org, group), balance));
			else resources.add(new StatementLine(group, groupLabel(org, group), balance.negate()));
		}
		BigDecimal totalCharges = sum(charges);
		BigDecimal totalResources = sum(resources);
		BigDecimal result = totalResources.subtract(totalCharges);

		// Bilan au 31 decembre (avant a-nouveaux) : soldes debiteurs a l'actif, crediteurs au passif.
		List<StatementLine> assets = new ArrayList<>();
		List<StatementLine> liabilities = new ArrayList<>();
		for (Map<String, Object> row : jdbc.queryForList("""
				select substr(a.number, 1, 2) as grp, sum(l.debit - l.credit) as balance
				from fin_journal_lines l join fin_journal_entries e on e.id = l.entry_id join fin_accounts a on a.id = l.account_id
				where e.organization_id = :org and e.status = 'POSTED' and e.currency = :currency
				  and e.entry_date <= :end and a.account_class between 1 and 5
				group by substr(a.number, 1, 2) having sum(l.debit - l.credit) <> 0 order by 1
				""", params)) {
			String group = (String) row.get("grp");
			BigDecimal balance = (BigDecimal) row.get("balance");
			// Fonds propres (classe 1) toujours au passif, en negatif si deficit ; amortissements (28)
			// toujours a l'actif, en deduction ; les autres comptes selon le sens de leur solde.
			boolean liability = group.startsWith("1") || (!group.startsWith("28") && balance.signum() < 0);
			if (liability) liabilities.add(new StatementLine(group, groupLabel(org, group), balance.negate()));
			else assets.add(new StatementLine(group, groupLabel(org, group), balance));
		}
		// Resultats pas encore cloture (cette annee et les precedentes) : produits - charges cumules.
		BigDecimal pending = jdbc.queryForObject("""
				select coalesce(sum(l.credit - l.debit), 0) from fin_journal_lines l join fin_journal_entries e on e.id = l.entry_id
				join fin_accounts a on a.id = l.account_id
				where e.organization_id = :org and e.status = 'POSTED' and e.currency = :currency and e.entry_date <= :end
				  and a.account_class in (6, 7)
				""", params, BigDecimal.class);
		if (pending != null && pending.signum() != 0) {
			liabilities.add(new StatementLine("13", "Résultat en instance de clôture", pending));
		}
		return new Statements(year, cur, assets, liabilities, sum(assets), sum(liabilities), charges, resources, totalCharges,
				totalResources, result, closed);
	}

	// =========================================================================
	// Export
	// =========================================================================

	/**
	 * Toutes les lignes d'ecriture validees de la periode, en CSV « ; » (UTF-8 avec BOM pour
	 * Excel). Le format TOM²PRO reprend ces colonnes ; son gabarit exact reste a confirmer.
	 */
	@Transactional(readOnly = true)
	public byte[] export(AuthenticatedUser user, LocalDate from, LocalDate to) {
		UUID org = treasury.organizationOf(user);
		LocalDate end = to == null ? LocalDate.now() : to;
		LocalDate start = from == null ? LocalDate.of(end.getYear(), 1, 1) : from;
		StringBuilder csv = new StringBuilder("﻿");
		csv.append("Journal;Numéro;Date;Compte;Libellé du compte;Libellé;Débit;Crédit;Devise;Projet;Ligne budgétaire\r\n");
		jdbc.query("""
				select j.code as journal, e.number, e.entry_date, a.number as account, a.label as account_label,
				       coalesce(l.label, e.label) as label, l.debit, l.credit, e.currency, p.code as project, b.code as budget_line
				from fin_journal_lines l join fin_journal_entries e on e.id = l.entry_id
				join fin_journals j on j.id = e.journal_id join fin_accounts a on a.id = l.account_id
				left join projects p on p.id = l.project_id left join budget_lines b on b.id = l.budget_line_id
				where e.organization_id = :org and e.status = 'POSTED' and e.entry_date between :from and :to
				order by e.entry_date, e.number, l.line_no
				""", new MapSqlParameterSource().addValue("org", org).addValue("from", Date.valueOf(start)).addValue("to", Date.valueOf(end)),
				row -> {
					csv.append(String.join(";", cell(row.getString("journal")), cell(row.getString("number")),
							row.getDate("entry_date").toLocalDate().toString(), cell(row.getString("account")),
							cell(row.getString("account_label")), cell(row.getString("label")),
							row.getBigDecimal("debit").toPlainString().replace('.', ','),
							row.getBigDecimal("credit").toPlainString().replace('.', ','), cell(row.getString("currency")),
							cell(row.getString("project")), cell(row.getString("budget_line")))).append("\r\n");
				});
		return csv.toString().getBytes(StandardCharsets.UTF_8);
	}

	// =========================================================================
	// Outils
	// =========================================================================

	private AssetView assetView(UUID id) {
		Map<String, Object> row = jdbc.queryForList("""
				select f.*, a.number as account_number, d.number as depreciation_number from fin_assets f
				join fin_accounts a on a.id = f.account_id join fin_accounts d on d.id = f.depreciation_account_id where f.id = :id
				""", new MapSqlParameterSource("id", id)).stream().findFirst().orElseThrow(() -> new NotFoundException(NOT_FOUND));
		Map<Integer, BigDecimal> dotations = new LinkedHashMap<>();
		jdbc.query("select year, amount from fin_asset_depreciations where asset_id = :id order by year", new MapSqlParameterSource("id", id),
				r -> { dotations.put(r.getInt("year"), r.getBigDecimal("amount")); });
		BigDecimal value = (BigDecimal) row.get("acquisition_value");
		BigDecimal depreciated = dotations.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
		return new AssetView(id, (UUID) row.get("project_id"), (String) row.get("label"), (String) row.get("account_number"),
				(String) row.get("depreciation_number"), ((java.sql.Date) row.get("acquisition_date")).toLocalDate(), value,
				(String) row.get("currency"), (Integer) row.get("useful_life_months"), depreciated, value.subtract(depreciated), dotations);
	}

	private BigDecimal depreciated(UUID assetId) {
		BigDecimal value = jdbc.queryForObject("select coalesce(sum(amount), 0) from fin_asset_depreciations where asset_id = :a",
				new MapSqlParameterSource("a", assetId), BigDecimal.class);
		return value == null ? BigDecimal.ZERO : value;
	}

	/** Compte d'amortissement : 28 suivi du numero sans son premier chiffre (244 -> 2844), sinon 284. */
	private FinAccount depreciationAccount(UUID org, FinAccount asset) {
		String specific = "28" + asset.getNumber().substring(1);
		return accountRepository.findByOrganizationIdAndNumber(org, specific).filter(FinAccount::isActive)
				.orElseGet(() -> posting.account(org, "284"));
	}

	private String groupLabel(UUID org, String group) {
		return accountRepository.findByOrganizationIdAndNumber(org, group).map(FinAccount::getLabel)
				.orElseGet(() -> jdbc.queryForList("select label from fin_accounts where organization_id = :org and number like :g order by length(number), number limit 1",
						new MapSqlParameterSource().addValue("org", org).addValue("g", group + "%"), String.class).stream().findFirst().orElse(group));
	}

	private static BigDecimal sum(List<StatementLine> lines) {
		return lines.stream().map(StatementLine::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
	}

	private static String cell(String value) {
		if (value == null) return "";
		String clean = value.replace("\r", " ").replace("\n", " ");
		return clean.contains(";") || clean.contains("\"") ? "\"" + clean.replace("\"", "\"\"") + "\"" : clean;
	}

	private void audit(AuthenticatedUser user, String action, String type, String id, String ip, String ua) {
		auditService.record(AuditService.ACTOR_USER, user.userId(), action, AuditService.OUTCOME_SUCCESS, null, type, id, ip, ua);
	}
}
