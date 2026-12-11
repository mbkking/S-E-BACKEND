// Ecritures generees par la chaine de la depense (M11, specification section 5).
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.ong.se.common.error.ConflictException;
import com.ong.se.finance.domain.Expense;
import com.ong.se.finance.domain.FinAccount;
import com.ong.se.finance.domain.FinJournal;
import com.ong.se.finance.domain.JournalEntry;
import com.ong.se.finance.domain.JournalLine;
import com.ong.se.finance.infrastructure.FinAccountRepository;
import com.ong.se.finance.infrastructure.FinJournalRepository;
import com.ong.se.finance.infrastructure.JournalEntryRepository;

/**
 * Chaque ecriture est creee dans la meme transaction que l'etape qui la provoque, validee
 * aussitot (numero continu, periode ouverte, equilibre), avec son origine
 * ({@code source_type}, {@code source_id} = la depense). Les lignes de charge portent les
 * imputations analytique et budgetaire de la depense.
 *
 * <pre>
 * Liquidation (facture)      ACH   D charge imputee        C 401 fournisseur
 * Paiement fournisseur       BQ/CA D 401 fournisseur       C 521 banque / 571 caisse
 * Petite depense decaissee   CA/BQ D charge imputee        C 571 / 521
 * Avance versee              CA/BQ D 421 personnel         C 571 / 521
 * Justification d'avance     OD    D charges des pieces    C 421
 * Reliquat rendu             CA/BQ D 571 / 521             C 421 (avance) ou charge (petite depense)
 * </pre>
 * Numeros de comptes indicatifs, a valider par l'expert-comptable (specification section 5).
 */
@Component
class ExpenseEntries {

	static final String SUPPLIERS = "401";
	static final String STAFF_ADVANCES = "421";
	static final String BANK = "521";
	static final String CASH = "571";

	private final AccountingService accounting;
	private final FinAccountRepository accountRepository;
	private final FinJournalRepository journalRepository;
	private final JournalEntryRepository entryRepository;
	private final JdbcTemplate jdbc;

	ExpenseEntries(AccountingService accounting, FinAccountRepository accountRepository,
			FinJournalRepository journalRepository, JournalEntryRepository entryRepository, JdbcTemplate jdbc) {
		this.accounting = accounting;
		this.accountRepository = accountRepository;
		this.journalRepository = journalRepository;
		this.entryRepository = entryRepository;
		this.jdbc = jdbc;
	}

	/** Une ligne a passer : compte, sens, montant, avec ou sans imputations de la depense. */
	record Movement(FinAccount account, boolean debit, BigDecimal amount, String label, boolean analytic) {
	}

	// -------------------------------------------------------------------------
	// Ecritures de la chaine
	// -------------------------------------------------------------------------

	JournalEntry liquidation(Expense expense, FinAccount supplierAccount, BigDecimal amount, LocalDate date,
			String label, UUID actor) {
		return post(expense, journal(expense, "ACH"), date, label, "EXPENSE_LIQUIDATION", actor, List.of(
				new Movement(charge(expense), true, amount, label, true),
				new Movement(supplierAccount, false, amount, label, false)));
	}

	/** Journal et compte de tresorerie : le compte choisi (lot 3), sinon la banque ou la caisse principale. */
	record Treasury(FinJournal journal, FinAccount account) {
	}

	Treasury treasury(Expense expense, String method, TreasuryService.Treasury chosen) {
		return chosen != null ? new Treasury(chosen.journal(), chosen.account())
				: new Treasury(treasuryJournal(expense, method), treasuryAccount(expense, method));
	}

	JournalEntry supplierPayment(Expense expense, FinAccount supplierAccount, Treasury treasury, BigDecimal amount,
			LocalDate date, String label, UUID actor) {
		return post(expense, treasury.journal(), date, label, "PAYMENT", actor, List.of(
				new Movement(supplierAccount, true, amount, label, false),
				new Movement(treasury.account(), false, amount, label, false)));
	}

	JournalEntry pettyDisbursement(Expense expense, Treasury treasury, BigDecimal amount, LocalDate date, String label,
			UUID actor) {
		return post(expense, treasury.journal(), date, label, "PETTY_DISBURSEMENT", actor, List.of(
				new Movement(charge(expense), true, amount, label, true),
				new Movement(treasury.account(), false, amount, label, false)));
	}

	JournalEntry advanceDisbursement(Expense expense, Treasury treasury, BigDecimal amount, LocalDate date, String label,
			UUID actor) {
		return post(expense, treasury.journal(), date, label, "ADVANCE_DISBURSEMENT", actor, List.of(
				new Movement(account(expense, STAFF_ADVANCES), true, amount, label, false),
				new Movement(treasury.account(), false, amount, label, false)));
	}

	/** Charges justifiees d'une avance : une ligne de charge par piece, contrepartie 421. */
	JournalEntry advanceJustification(Expense expense, List<Movement> charges, LocalDate date, String label, UUID actor) {
		BigDecimal total = charges.stream().map(Movement::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
		List<Movement> movements = new ArrayList<>(charges);
		movements.add(new Movement(account(expense, STAFF_ADVANCES), false, total, label, false));
		return post(expense, journal(expense, "OD"), date, label, "ADVANCE_JUSTIFICATION", actor, movements);
	}

	/** Reliquat rendu en caisse : il solde l'avance (421) ou reduit la charge d'une petite depense. */
	JournalEntry returnedCash(Expense expense, FinAccount credited, boolean analytic, BigDecimal amount, LocalDate date,
			String label, UUID actor) {
		return post(expense, treasuryJournal(expense, "CASH"), date, label, "RETURNED_CASH", actor, List.of(
				new Movement(treasuryAccount(expense, "CASH"), true, amount, label, false),
				new Movement(credited, false, amount, label, analytic)));
	}

	// -------------------------------------------------------------------------
	// Controles
	// -------------------------------------------------------------------------

	/** Solde de tresorerie suffisant pour payer ou decaisser (dans la devise de la depense). */
	void requireTreasury(Expense expense, String method, BigDecimal amount) {
		String prefix = isCash(method) ? CASH : BANK;
		BigDecimal balance = jdbc.queryForObject("""
				select coalesce(sum(l.debit - l.credit), 0)
				from fin_journal_lines l
				join fin_journal_entries e on e.id = l.entry_id
				join fin_accounts a on a.id = l.account_id
				where e.organization_id = ? and e.status = 'POSTED' and e.currency = ? and a.number like ?
				""", BigDecimal.class, expense.getOrganizationId(), expense.getCurrency(), prefix + "%");
		if (balance == null || balance.compareTo(amount) < 0) {
			throw new ConflictException("Trésorerie insuffisante (" + (isCash(method) ? "caisse" : "banque") + ") : solde "
					+ (balance == null ? "0" : balance.toPlainString()) + " " + expense.getCurrency() + ".");
		}
	}

	/** Solde du compte 421 pour cette avance (ecritures dont elle est l'origine). */
	BigDecimal advanceBalance(Expense expense) {
		BigDecimal balance = jdbc.queryForObject("""
				select coalesce(sum(l.debit - l.credit), 0)
				from fin_journal_lines l
				join fin_journal_entries e on e.id = l.entry_id
				join fin_accounts a on a.id = l.account_id
				where e.source_id = ? and e.status = 'POSTED' and a.number like ?
				""", BigDecimal.class, expense.getId(), STAFF_ADVANCES + "%");
		return balance == null ? BigDecimal.ZERO : balance;
	}

	List<JournalEntry> entriesOf(Expense expense) {
		List<UUID> ids = jdbc.queryForList(
				"select id from fin_journal_entries where source_id = ? order by entry_date, number",
				UUID.class, expense.getId());
		return entryRepository.findAllById(ids).stream()
				.sorted((a, b) -> String.valueOf(a.getNumber()).compareTo(String.valueOf(b.getNumber())))
				.toList();
	}

	FinAccount account(Expense expense, String number) {
		return accountRepository.findByOrganizationIdAndNumber(expense.getOrganizationId(), number)
				.filter(FinAccount::isActive)
				.orElseThrow(() -> new ConflictException("Compte " + number
						+ " absent du plan comptable : installez le plan par defaut ou creez-le."));
	}

	static boolean isCash(String method) {
		return "CASH".equals(method);
	}

	// -------------------------------------------------------------------------
	// Outils
	// -------------------------------------------------------------------------

	private JournalEntry post(Expense expense, FinJournal journal, LocalDate date, String label, String source,
			UUID actor, List<Movement> movements) {
		JournalEntry entry = new JournalEntry(expense.getOrganizationId(), journal, date, label, expense.getCurrency(), actor);
		entry.setSource(source, expense.getId());

		List<JournalLine> lines = new ArrayList<>();
		for (Movement movement : movements) {
			JournalLine line = movement.debit()
					? new JournalLine(movement.account(), movement.amount(), BigDecimal.ZERO, movement.label())
					: new JournalLine(movement.account(), BigDecimal.ZERO, movement.amount(), movement.label());
			// Le projet est toujours porte ; les axes et la ligne budgetaire sur les charges seulement.
			if (movement.analytic()) {
				line.setAnalytics(expense.getProjectId(), expense.getComponentId(), expense.getSubcomponentId(),
						expense.getActivityId(), expense.getDonorId(), expense.getZoneId(), expense.getBudgetLineId());
			} else {
				line.setAnalytics(expense.getProjectId(), null, null, null, expense.getDonorId(), null, null);
			}
			lines.add(line);
		}
		entry.replaceLines(lines);
		entryRepository.save(entry);
		accounting.post(entry, actor);
		return entry;
	}

	private FinAccount charge(Expense expense) {
		if (expense.getAccount() == null) throw new ConflictException("Dépense non imputée : compte de charge manquant.");
		return expense.getAccount();
	}

	private FinJournal journal(Expense expense, String code) {
		return journalRepository.findByOrganizationIdAndCode(expense.getOrganizationId(), code)
				.filter(FinJournal::isActive)
				.orElseThrow(() -> new ConflictException("Journal " + code + " absent : installez les journaux par défaut."));
	}

	private FinJournal treasuryJournal(Expense expense, String method) {
		return journal(expense, isCash(method) ? "CA1" : "BQ1");
	}

	private FinAccount treasuryAccount(Expense expense, String method) {
		return account(expense, isCash(method) ? CASH : BANK);
	}
}
