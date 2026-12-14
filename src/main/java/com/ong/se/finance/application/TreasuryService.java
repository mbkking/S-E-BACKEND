// Tresorerie M11 (lot 3) : comptes, virements internes, arretes de caisse, rapprochements.
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.error.ValidationException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.common.security.ScopeGuard;
import com.ong.se.finance.api.dto.TreasuryDtos.CashCountRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.CashCountView;
import com.ong.se.finance.api.dto.TreasuryDtos.DecisionRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.ReconciliationLine;
import com.ong.se.finance.api.dto.TreasuryDtos.ReconciliationRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.ReconciliationView;
import com.ong.se.finance.api.dto.TreasuryDtos.TransferRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.TransferView;
import com.ong.se.finance.api.dto.TreasuryDtos.TreasuryAccountRequest;
import com.ong.se.finance.api.dto.TreasuryDtos.TreasuryAccountView;
import com.ong.se.finance.application.PostingService.Posting;
import com.ong.se.finance.domain.FinAccount;
import com.ong.se.finance.domain.FinJournal;
import com.ong.se.finance.domain.JournalEntry;
import com.ong.se.finance.infrastructure.FinAccountRepository;
import com.ong.se.finance.infrastructure.FinJournalRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;

/**
 * Chaque compte de tresorerie a son sous-compte (521x banque, 571x caisse) et son journal
 * (BQn, CAn). Regles :
 * <ul>
 * <li>virement interne : prepare par le comptable, valide par un autre (financier) ; deux
 * ecritures par le compte 585 ; meme devise ; solde du compte debite suffisant ;</li>
 * <li>arrete de caisse : solde compte declare par le comptable, compare au solde theorique,
 * valide par un autre ; un ecart exige un commentaire ;</li>
 * <li>rapprochement : pointage des operations du releve ; validation par un autre que le
 * preparateur, a ecart nul ; une ligne n'est pointee que dans un rapprochement valide.</li>
 * </ul>
 */
@Service
public class TreasuryService {

	/** Date d'une opération de trésorerie : aujourd'hui par défaut, jamais dans le futur. */
	private static LocalDate notFuture(LocalDate date, String field, String what) {
		LocalDate value = date == null ? LocalDate.now() : date;
		com.ong.se.project.application.ProjectPeriod.requireNotFuture(value, field, what);
		return value;
	}

	private static final String NOT_FOUND = "Ressource introuvable.";

	private final NamedParameterJdbcTemplate jdbc;
	private final FinAccountRepository accountRepository;
	private final FinJournalRepository journalRepository;
	private final PostingService posting;
	private final UserRepository userRepository;
	private final PermissionEvaluator permissions;
	private final ScopeGuard scopeGuard;
	private final AuditService auditService;

	public TreasuryService(JdbcTemplate jdbcTemplate, FinAccountRepository accountRepository,
			FinJournalRepository journalRepository, PostingService posting, UserRepository userRepository,
			PermissionEvaluator permissions, ScopeGuard scopeGuard, AuditService auditService) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
		this.accountRepository = accountRepository;
		this.journalRepository = journalRepository;
		this.posting = posting;
		this.userRepository = userRepository;
		this.permissions = permissions;
		this.scopeGuard = scopeGuard;
		this.auditService = auditService;
	}

	/** Compte de tresorerie charge pour une operation. */
	record Treasury(UUID id, UUID org, String type, String label, FinAccount account, FinJournal journal, UUID projectId,
			String currency) {

		boolean isCash() {
			return "CASH".equals(type);
		}
	}

	// =========================================================================
	// Comptes
	// =========================================================================

	@Transactional(readOnly = true)
	public List<TreasuryAccountView> accounts(AuthenticatedUser user) {
		UUID org = organizationOf(user);
		return jdbc.query("""
				select t.*, a.number as account_number, j.code as journal_code,
				       coalesce((select sum(l.debit - l.credit) from fin_journal_lines l
				                 join fin_journal_entries e on e.id = l.entry_id
				                 where l.account_id = t.account_id and e.status = 'POSTED'), 0) as balance
				from fin_treasury_accounts t
				join fin_accounts a on a.id = t.account_id
				join fin_journals j on j.id = t.journal_id
				where t.organization_id = :org
				order by t.type, t.label
				""", new MapSqlParameterSource("org", org), (row, i) -> new TreasuryAccountView(
				row.getObject("id", UUID.class), row.getString("type"), row.getString("label"),
				row.getObject("account_id", UUID.class), row.getString("account_number"),
				row.getObject("journal_id", UUID.class), row.getString("journal_code"),
				row.getObject("project_id", UUID.class), row.getString("currency"), row.getString("bank_name"),
				row.getString("iban_masked"), row.getBoolean("active"), row.getBigDecimal("balance")));
	}

	/**
	 * Cree un compte : sous-compte suivant (5211, 5212... ou 5711...) et journal dedie
	 * (BQ2, CA2...). Le numero bancaire n'est conserve que masque.
	 */
	@Transactional
	public TreasuryAccountView create(AuthenticatedUser user, TreasuryAccountRequest request, String ip, String ua) {
		UUID org = organizationOf(user);
		String type = parseType(request.type());
		String currency = currencyOf(request.currency());
		if (request.projectId() != null) scopeGuard.requireProject(user.userId(), request.projectId());

		String parent = "BANK".equals(type) ? "521" : "571";
		FinAccount parentAccount = posting.account(org, parent);
		FinAccount account = accountRepository.saveAndFlush(new FinAccount(org, nextNumber(org, parent), request.label().trim(),
				parentAccount.getNumber(), false));
		FinJournal journal = journalRepository.saveAndFlush(new FinJournal(org, nextJournalCode(org, "BANK".equals(type) ? "BQ" : "CA"),
				request.label().trim(), "BANK".equals(type) ? FinJournal.Type.BANK : FinJournal.Type.CASH));

		UUID id = insertTreasury(org, type, request.label().trim(), account.getId(), journal.getId(), request.projectId(), currency,
				blankToNull(request.bankName()), mask(request.iban()));
		journal.setTreasuryAccountId(id);
		journalRepository.save(journal);
		audit(user, "TREASURY_ACCOUNT_CREATED", "TreasuryAccount", id, ip, ua);
		return find(user, id);
	}

	/**
	 * Rattache la banque et la caisse principales (journaux BQ1 et CA1, comptes 521 et 571)
	 * a des comptes de tresorerie, sans rien changer aux ecritures existantes.
	 */
	@Transactional
	public List<TreasuryAccountView> initialize(AuthenticatedUser user, String ip, String ua) {
		UUID org = organizationOf(user);
		for (String[] spec : new String[][] { { "BANK", "BQ1", "521", "Banque principale" }, { "CASH", "CA1", "571", "Caisse principale" } }) {
			FinJournal journal = posting.journal(org, spec[1]);
			if (journal.getTreasuryAccountId() != null) continue;
			FinAccount account = posting.account(org, spec[2]);
			Integer used = jdbc.queryForObject("select count(*) from fin_treasury_accounts where account_id = :a",
					new MapSqlParameterSource("a", account.getId()), Integer.class);
			if (used != null && used > 0) continue;
			UUID id = insertTreasury(org, spec[0], spec[3], account.getId(), journal.getId(), null, "XOF", null, null);
			journal.setTreasuryAccountId(id);
			journalRepository.save(journal);
		}
		audit(user, "TREASURY_INITIALIZED", "Organization", org, ip, ua);
		return accounts(user);
	}

	@Transactional(readOnly = true)
	public TreasuryAccountView find(AuthenticatedUser user, UUID id) {
		return accounts(user).stream().filter(item -> item.id().equals(id)).findFirst()
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	/** Compte charge pour une operation, dans l'organisation de l'utilisateur. */
	Treasury load(UUID org, UUID id) {
		List<Treasury> rows = jdbc.query("select * from fin_treasury_accounts where id = :id and organization_id = :org",
				new MapSqlParameterSource().addValue("id", id).addValue("org", org), (row, i) -> new Treasury(
						row.getObject("id", UUID.class), org, row.getString("type"), row.getString("label"),
						accountRepository.findById(row.getObject("account_id", UUID.class)).orElseThrow(),
						journalRepository.findById(row.getObject("journal_id", UUID.class)).orElseThrow(),
						row.getObject("project_id", UUID.class), row.getString("currency")));
		Treasury treasury = rows.stream().findFirst().orElseThrow(() -> new ValidationException("treasuryAccountId", "compte de trésorerie introuvable"));
		Boolean active = jdbc.queryForObject("select active from fin_treasury_accounts where id = :id", new MapSqlParameterSource("id", id), Boolean.class);
		if (!Boolean.TRUE.equals(active)) throw new ValidationException("treasuryAccountId", "compte de trésorerie inactif");
		return treasury;
	}

	/** Solde comptable d'un compte a une date (incluse). */
	BigDecimal balance(UUID accountId, LocalDate asOf) {
		BigDecimal balance = jdbc.queryForObject("""
				select coalesce(sum(l.debit - l.credit), 0) from fin_journal_lines l
				join fin_journal_entries e on e.id = l.entry_id
				where l.account_id = :account and e.status = 'POSTED' and e.entry_date <= :asOf
				""", new MapSqlParameterSource().addValue("account", accountId).addValue("asOf", Date.valueOf(asOf)), BigDecimal.class);
		return balance == null ? BigDecimal.ZERO : balance;
	}

	void requireFunds(Treasury treasury, BigDecimal amount) {
		BigDecimal balance = balance(treasury.account().getId(), LocalDate.now().plusYears(100));
		if (balance.compareTo(amount) < 0) {
			throw new ConflictException("Solde insuffisant sur « " + treasury.label() + " » : " + balance.toPlainString() + " "
					+ treasury.currency() + ".");
		}
	}

	// =========================================================================
	// Virements internes
	// =========================================================================

	@Transactional(readOnly = true)
	public List<TransferView> transfers(AuthenticatedUser user) {
		UUID org = organizationOf(user);
		return jdbc.query("""
				select t.*, f.label as from_label, d.label as to_label, f.currency
				from fin_cash_transfers t
				join fin_treasury_accounts f on f.id = t.from_account_id
				join fin_treasury_accounts d on d.id = t.to_account_id
				where t.organization_id = :org order by t.created_at desc limit 200
				""", new MapSqlParameterSource("org", org), (row, i) -> {
			UUID requester = row.getObject("requested_by", UUID.class);
			String status = row.getString("status");
			List<String> actions = "PENDING".equals(status) && permissions.hasPermission(user.userId(), "cash:close")
					&& !user.userId().equals(requester) ? List.of("validate", "reject") : List.of();
			return new TransferView(row.getObject("id", UUID.class), row.getObject("from_account_id", UUID.class),
					row.getString("from_label"), row.getObject("to_account_id", UUID.class), row.getString("to_label"),
					row.getBigDecimal("amount"), row.getString("currency"), row.getDate("transfer_date").toLocalDate(),
					row.getString("label"), status, requester, row.getObject("decided_by", UUID.class),
					instant(row.getTimestamp("decided_at")), row.getString("decision_comment"), actions);
		});
	}

	@Transactional
	public TransferView requestTransfer(AuthenticatedUser user, TransferRequest request, String ip, String ua) {
		UUID org = organizationOf(user);
		Treasury from = load(org, request.fromAccountId());
		Treasury to = load(org, request.toAccountId());
		if (from.id().equals(to.id())) throw new ValidationException("toAccountId", "comptes identiques");
		if (!from.currency().equals(to.currency())) throw new ValidationException("toAccountId", "les deux comptes doivent avoir la même devise");
		if (request.amount() == null || request.amount().signum() <= 0) throw new ValidationException("amount", "montant strictement positif requis");

		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into fin_cash_transfers (id, organization_id, from_account_id, to_account_id, amount, transfer_date, label, requested_by)
				values (:id, :org, :from, :to, :amount, :date, :label, :user)
				""", new MapSqlParameterSource().addValue("id", id).addValue("org", org).addValue("from", from.id())
				.addValue("to", to.id()).addValue("amount", request.amount())
				.addValue("date", Date.valueOf(notFuture(request.transferDate(), "transferDate", "Le virement")))
				.addValue("label", blankToNull(request.label())).addValue("user", user.userId()));
		audit(user, "CASH_TRANSFER_REQUESTED", "CashTransfer", id, ip, ua);
		return transfers(user).stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow();
	}

	/** Decision du financier : validation (deux ecritures par le 585) ou rejet motive. */
	@Transactional
	public TransferView decideTransfer(AuthenticatedUser user, UUID id, DecisionRequest request, String ip, String ua) {
		UUID org = organizationOf(user);
		Map<String, Object> row = jdbc.queryForList("select * from fin_cash_transfers where id = :id and organization_id = :org",
				new MapSqlParameterSource().addValue("id", id).addValue("org", org)).stream().findFirst()
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
		if (!"PENDING".equals(row.get("status"))) throw new ConflictException("Ce virement est déjà traité.");
		if (user.userId().equals(row.get("requested_by"))) {
			throw new ApiException(ErrorCode.ACCESS_DENIED, "Vous ne pouvez pas valider le virement que vous avez préparé.");
		}

		boolean approve = request != null && Boolean.TRUE.equals(request.approve());
		String comment = request == null ? null : blankToNull(request.comment());
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("id", id).addValue("user", user.userId()).addValue("comment", comment);
		if (!approve) {
			if (comment == null || comment.length() < 5) throw new ValidationException("comment", "motif obligatoire (5 caractères au moins)");
			jdbc.update("update fin_cash_transfers set status = 'REJECTED', decided_by = :user, decided_at = now(), decision_comment = :comment where id = :id", params);
			audit(user, "CASH_TRANSFER_REJECTED", "CashTransfer", id, ip, ua);
		} else {
			Treasury from = load(org, (UUID) row.get("from_account_id"));
			Treasury to = load(org, (UUID) row.get("to_account_id"));
			BigDecimal amount = (BigDecimal) row.get("amount");
			LocalDate date = ((java.sql.Date) row.get("transfer_date")).toLocalDate();
			requireFunds(from, amount);
			FinAccount internal = posting.account(org, "585");
			String label = row.get("label") == null ? "Virement " + from.label() + " vers " + to.label() : (String) row.get("label");
			JournalEntry out = posting.post(org, from.journal(), date, label, from.currency(), "CASH_TRANSFER", id, user.userId(), List.of(
					Posting.debit(internal, amount, label, from.projectId(), null),
					Posting.credit(from.account(), amount, label, from.projectId(), null)));
			JournalEntry in = posting.post(org, to.journal(), date, label, to.currency(), "CASH_TRANSFER", id, user.userId(), List.of(
					Posting.debit(to.account(), amount, label, to.projectId(), null),
					Posting.credit(internal, amount, label, to.projectId(), null)));
			jdbc.update("""
					update fin_cash_transfers set status = 'VALIDATED', decided_by = :user, decided_at = now(),
					decision_comment = :comment, out_entry_id = :out, in_entry_id = :in where id = :id
					""", params.addValue("out", out.getId()).addValue("in", in.getId()));
			audit(user, "CASH_TRANSFER_VALIDATED", "CashTransfer", id, ip, ua);
		}
		return transfers(user).stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow();
	}

	// =========================================================================
	// Arretes de caisse
	// =========================================================================

	@Transactional(readOnly = true)
	public List<CashCountView> cashCounts(AuthenticatedUser user, UUID treasuryId) {
		load(organizationOf(user), treasuryId);
		return jdbc.query("select * from fin_cash_counts where treasury_account_id = :t order by counted_at desc, created_at desc",
				new MapSqlParameterSource("t", treasuryId), (row, i) -> {
					String status = row.getString("status");
					UUID counter = row.getObject("counted_by", UUID.class);
					List<String> actions = "DRAFT".equals(status) && permissions.hasPermission(user.userId(), "cash:close")
							&& !user.userId().equals(counter) ? List.of("validate") : List.of();
					return new CashCountView(row.getObject("id", UUID.class), treasuryId, row.getDate("counted_at").toLocalDate(),
							row.getBigDecimal("theoretical_balance"), row.getBigDecimal("counted_balance"),
							row.getBigDecimal("difference"), row.getString("comment"), status, counter,
							row.getObject("closed_by", UUID.class), instant(row.getTimestamp("closed_at")), actions);
				});
	}

	@Transactional
	public CashCountView declareCashCount(AuthenticatedUser user, UUID treasuryId, CashCountRequest request, String ip, String ua) {
		Treasury treasury = load(organizationOf(user), treasuryId);
		if (!treasury.isCash()) throw new ValidationException("treasuryAccountId", "un arrêté de caisse porte sur une caisse");
		if (request.countedBalance().signum() < 0) throw new ValidationException("countedBalance", "montant négatif");

		LocalDate date = notFuture(request.countedAt(), "countedAt", "L'arrêté de caisse");
		BigDecimal theoretical = balance(treasury.account().getId(), date);
		BigDecimal difference = request.countedBalance().subtract(theoretical);
		String comment = blankToNull(request.comment());
		if (difference.signum() != 0 && comment == null) {
			throw new ValidationException("comment", "écart de " + difference.toPlainString() + " : expliquez-le");
		}
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into fin_cash_counts (id, treasury_account_id, counted_at, theoretical_balance, counted_balance, difference, comment, counted_by)
				values (:id, :t, :date, :theoretical, :counted, :difference, :comment, :user)
				""", new MapSqlParameterSource().addValue("id", id).addValue("t", treasuryId).addValue("date", Date.valueOf(date))
				.addValue("theoretical", theoretical).addValue("counted", request.countedBalance()).addValue("difference", difference)
				.addValue("comment", comment).addValue("user", user.userId()));
		audit(user, "CASH_COUNT_DECLARED", "CashCount", id, ip, ua);
		return cashCounts(user, treasuryId).stream().filter(item -> item.id().equals(id)).findFirst().orElseThrow();
	}

	@Transactional
	public CashCountView validateCashCount(AuthenticatedUser user, UUID countId, String ip, String ua) {
		Map<String, Object> row = jdbc.queryForList("select * from fin_cash_counts where id = :id", new MapSqlParameterSource("id", countId))
				.stream().findFirst().orElseThrow(() -> new NotFoundException(NOT_FOUND));
		UUID treasuryId = (UUID) row.get("treasury_account_id");
		load(organizationOf(user), treasuryId);
		if (!"DRAFT".equals(row.get("status"))) throw new ConflictException("Arrêté déjà validé.");
		if (user.userId().equals(row.get("counted_by"))) {
			throw new ApiException(ErrorCode.ACCESS_DENIED, "L'arrêté est validé par une autre personne que celle qui a compté.");
		}
		jdbc.update("update fin_cash_counts set status = 'VALIDATED', closed_by = :user, closed_at = now() where id = :id",
				new MapSqlParameterSource().addValue("id", countId).addValue("user", user.userId()));
		audit(user, "CASH_COUNT_VALIDATED", "CashCount", countId, ip, ua);
		return cashCounts(user, treasuryId).stream().filter(item -> item.id().equals(countId)).findFirst().orElseThrow();
	}

	// =========================================================================
	// Rapprochements bancaires
	// =========================================================================

	/** Operations du compte jusqu'a la date, pas encore pointees dans un rapprochement valide. */
	@Transactional(readOnly = true)
	public List<ReconciliationLine> candidates(AuthenticatedUser user, UUID treasuryId, LocalDate statementDate) {
		Treasury treasury = load(organizationOf(user), treasuryId);
		return candidateLines(treasury, statementDate == null ? LocalDate.now() : statementDate, Set.of());
	}

	private List<ReconciliationLine> candidateLines(Treasury treasury, LocalDate date, Set<UUID> matched) {
		return jdbc.query("""
				select l.id as line_id, e.id as entry_id, e.number, e.entry_date, coalesce(l.label, e.label) as label, l.debit, l.credit
				from fin_journal_lines l
				join fin_journal_entries e on e.id = l.entry_id
				where l.account_id = :account and e.status = 'POSTED' and e.entry_date <= :date
				  and not exists (select 1 from fin_bank_reconciliation_items i
				                  join fin_bank_reconciliations r on r.id = i.reconciliation_id
				                  where i.journal_line_id = l.id and r.status = 'VALIDATED')
				order by e.entry_date, e.number
				""", new MapSqlParameterSource().addValue("account", treasury.account().getId()).addValue("date", Date.valueOf(date)),
				(row, i) -> new ReconciliationLine(row.getObject("line_id", UUID.class), row.getObject("entry_id", UUID.class),
						row.getString("number"), row.getDate("entry_date").toLocalDate(), row.getString("label"),
						row.getBigDecimal("debit"), row.getBigDecimal("credit"), matched.contains(row.getObject("line_id", UUID.class))));
	}

	@Transactional(readOnly = true)
	public List<ReconciliationView> reconciliations(AuthenticatedUser user, UUID treasuryId) {
		load(organizationOf(user), treasuryId);
		List<UUID> ids = jdbc.queryForList("select id from fin_bank_reconciliations where treasury_account_id = :t order by statement_date desc, created_at desc",
				new MapSqlParameterSource("t", treasuryId), UUID.class);
		return ids.stream().map(id -> reconciliation(user, id)).toList();
	}

	@Transactional(readOnly = true)
	public ReconciliationView reconciliation(AuthenticatedUser user, UUID id) {
		Map<String, Object> row = jdbc.queryForList("select * from fin_bank_reconciliations where id = :id", new MapSqlParameterSource("id", id))
				.stream().findFirst().orElseThrow(() -> new NotFoundException(NOT_FOUND));
		UUID treasuryId = (UUID) row.get("treasury_account_id");
		Treasury treasury = load(organizationOf(user), treasuryId);
		Set<UUID> matched = new HashSet<>(jdbc.queryForList("select journal_line_id from fin_bank_reconciliation_items where reconciliation_id = :id",
				new MapSqlParameterSource("id", id), UUID.class));
		LocalDate date = ((java.sql.Date) row.get("statement_date")).toLocalDate();
		String status = (String) row.get("status");
		List<ReconciliationLine> lines = "VALIDATED".equals(status)
				? jdbc.query("""
						select l.id as line_id, e.id as entry_id, e.number, e.entry_date, coalesce(l.label, e.label) as label, l.debit, l.credit
						from fin_bank_reconciliation_items i join fin_journal_lines l on l.id = i.journal_line_id
						join fin_journal_entries e on e.id = l.entry_id where i.reconciliation_id = :id order by e.entry_date
						""", new MapSqlParameterSource("id", id), (r, i) -> new ReconciliationLine(r.getObject("line_id", UUID.class),
						r.getObject("entry_id", UUID.class), r.getString("number"), r.getDate("entry_date").toLocalDate(),
						r.getString("label"), r.getBigDecimal("debit"), r.getBigDecimal("credit"), true))
				: candidateLines(treasury, date, matched);
		UUID preparer = (UUID) row.get("prepared_by");
		BigDecimal gap = (BigDecimal) row.get("gap");
		List<String> actions = "DRAFT".equals(status) && permissions.hasPermission(user.userId(), "bank:reconcile")
				&& !user.userId().equals(preparer) && gap.signum() == 0 ? List.of("validate") : List.of();
		return new ReconciliationView(id, treasuryId, date, (BigDecimal) row.get("statement_balance"), (BigDecimal) row.get("book_balance"),
				(BigDecimal) row.get("unmatched_balance"), gap, status, preparer, (UUID) row.get("validated_by"),
				instant((java.sql.Timestamp) row.get("validated_at")), lines, actions);
	}

	/** Prepare un rapprochement : ecart = releve - (solde comptable - operations non pointees). */
	@Transactional
	public ReconciliationView prepareReconciliation(AuthenticatedUser user, UUID treasuryId, ReconciliationRequest request, String ip, String ua) {
		Treasury treasury = load(organizationOf(user), treasuryId);
		if (treasury.isCash()) throw new ValidationException("treasuryAccountId", "le rapprochement porte sur un compte bancaire");
		notFuture(request.statementDate(), "statementDate", "Le relevé bancaire");
		Set<UUID> matched = new HashSet<>(request.matchedLineIds() == null ? List.of() : request.matchedLineIds());
		List<ReconciliationLine> candidates = candidateLines(treasury, request.statementDate(), matched);
		Set<UUID> known = new HashSet<>();
		candidates.forEach(line -> known.add(line.lineId()));
		if (!known.containsAll(matched)) throw new ValidationException("matchedLineIds", "opération hors du compte ou déjà rapprochée");

		BigDecimal book = balance(treasury.account().getId(), request.statementDate());
		BigDecimal unmatched = candidates.stream().filter(line -> !matched.contains(line.lineId()))
				.map(line -> line.debit().subtract(line.credit())).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal gap = request.statementBalance().subtract(book.subtract(unmatched));

		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into fin_bank_reconciliations (id, treasury_account_id, statement_date, statement_balance, book_balance, unmatched_balance, gap, prepared_by)
				values (:id, :t, :date, :statement, :book, :unmatched, :gap, :user)
				""", new MapSqlParameterSource().addValue("id", id).addValue("t", treasuryId).addValue("date", Date.valueOf(request.statementDate()))
				.addValue("statement", request.statementBalance()).addValue("book", book).addValue("unmatched", unmatched)
				.addValue("gap", gap).addValue("user", user.userId()));
		for (UUID lineId : matched) {
			jdbc.update("insert into fin_bank_reconciliation_items (reconciliation_id, journal_line_id) values (:r, :l)",
					new MapSqlParameterSource().addValue("r", id).addValue("l", lineId));
		}
		audit(user, "BANK_RECONCILIATION_PREPARED", "BankReconciliation", id, ip, ua);
		return reconciliation(user, id);
	}

	@Transactional
	public ReconciliationView validateReconciliation(AuthenticatedUser user, UUID id, String ip, String ua) {
		ReconciliationView view = reconciliation(user, id);
		if (!"DRAFT".equals(view.status())) throw new ConflictException("Rapprochement déjà validé.");
		if (user.userId().equals(view.preparedBy())) {
			throw new ApiException(ErrorCode.ACCESS_DENIED, "Le rapprochement est validé par une autre personne que celle qui l'a préparé.");
		}
		if (view.gap().signum() != 0) {
			throw new ConflictException("Écart de " + view.gap().toPlainString() + " : pointez les opérations ou passez les écritures manquantes.");
		}
		jdbc.update("update fin_bank_reconciliations set status = 'VALIDATED', validated_by = :user, validated_at = now() where id = :id",
				new MapSqlParameterSource().addValue("id", id).addValue("user", user.userId()));
		audit(user, "BANK_RECONCILIATION_VALIDATED", "BankReconciliation", id, ip, ua);
		return reconciliation(user, id);
	}

	// =========================================================================
	// Outils
	// =========================================================================

	private UUID insertTreasury(UUID org, String type, String label, UUID accountId, UUID journalId, UUID projectId,
			String currency, String bankName, String iban) {
		UUID id = UUID.randomUUID();
		jdbc.update("""
				insert into fin_treasury_accounts (id, organization_id, type, label, account_id, journal_id, project_id, currency, bank_name, iban_masked)
				values (:id, :org, :type, :label, :account, :journal, :project, :currency, :bank, :iban)
				""", new MapSqlParameterSource().addValue("id", id).addValue("org", org).addValue("type", type).addValue("label", label)
				.addValue("account", accountId).addValue("journal", journalId).addValue("project", projectId)
				.addValue("currency", currency).addValue("bank", bankName).addValue("iban", iban));
		return id;
	}

	private String nextNumber(UUID org, String parent) {
		List<String> used = accountRepository.findByOrganizationIdOrderByNumberAsc(org).stream().map(FinAccount::getNumber)
				.filter(number -> number.startsWith(parent) && number.length() == parent.length() + 1).toList();
		for (int i = 1; i <= 9; i++) {
			if (!used.contains(parent + i)) return parent + i;
		}
		throw new ConflictException("Plus de sous-compte libre sous " + parent + ".");
	}

	private String nextJournalCode(UUID org, String prefix) {
		for (int i = 2; i <= 99; i++) {
			if (journalRepository.findByOrganizationIdAndCode(org, prefix + i).isEmpty()) return prefix + i;
		}
		throw new ConflictException("Plus de code de journal libre.");
	}

	/** Seuls les 4 derniers caracteres sont conserves : jamais de numero complet en base. */
	private static String mask(String iban) {
		if (iban == null || iban.isBlank()) return null;
		String compact = iban.replace(" ", "");
		return "•••• " + compact.substring(Math.max(0, compact.length() - 4));
	}

	private static String parseType(String raw) {
		String type = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
		if (!type.equals("BANK") && !type.equals("CASH")) throw new ValidationException("type", "BANK ou CASH");
		return type;
	}

	private static String currencyOf(String raw) {
		if (raw == null || raw.isBlank()) return "XOF";
		String currency = raw.trim().toUpperCase(Locale.ROOT);
		if (!currency.matches("[A-Z]{3}")) throw new ValidationException("currency", "code ISO à 3 lettres");
		return currency;
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private static Instant instant(java.sql.Timestamp timestamp) {
		return timestamp == null ? null : timestamp.toInstant();
	}

	UUID organizationOf(AuthenticatedUser user) {
		return userRepository.findById(user.userId())
				.filter(item -> item.getOrganization() != null)
				.map(item -> item.getOrganization().getId())
				.orElseThrow(() -> new NotFoundException(NOT_FOUND));
	}

	private void audit(AuthenticatedUser user, String action, String type, UUID id, String ip, String ua) {
		auditService.record(AuditService.ACTOR_USER, user.userId(), action, AuditService.OUTCOME_SUCCESS, null, type,
				id.toString(), ip, ua);
	}
}
