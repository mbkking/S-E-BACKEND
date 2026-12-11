// Passation d'ecritures generees par les operations M11 (tresorerie, bailleurs, cloture).
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.ong.se.common.error.ConflictException;
import com.ong.se.finance.domain.FinAccount;
import com.ong.se.finance.domain.FinJournal;
import com.ong.se.finance.domain.JournalEntry;
import com.ong.se.finance.domain.JournalLine;
import com.ong.se.finance.infrastructure.FinAccountRepository;
import com.ong.se.finance.infrastructure.FinJournalRepository;
import com.ong.se.finance.infrastructure.JournalEntryRepository;

/**
 * Cree une ecriture a partir de lignes deja calculees et la valide aussitot (meme
 * transaction, numero continu, periode ouverte, equilibre : regles R5 a R7 de
 * {@link AccountingService#post}).
 */
@Component
class PostingService {

	/** Une ligne : compte, debit ou credit, libelle, projet et bailleur facultatifs. */
	record Posting(FinAccount account, BigDecimal debit, BigDecimal credit, String label, UUID projectId, UUID donorId,
			UUID budgetLineId) {

		static Posting debit(FinAccount account, BigDecimal amount, String label, UUID projectId, UUID donorId) {
			return new Posting(account, amount, BigDecimal.ZERO, label, projectId, donorId, null);
		}

		static Posting credit(FinAccount account, BigDecimal amount, String label, UUID projectId, UUID donorId) {
			return new Posting(account, BigDecimal.ZERO, amount, label, projectId, donorId, null);
		}
	}

	private final AccountingService accounting;
	private final FinAccountRepository accountRepository;
	private final FinJournalRepository journalRepository;
	private final JournalEntryRepository entryRepository;

	PostingService(AccountingService accounting, FinAccountRepository accountRepository,
			FinJournalRepository journalRepository, JournalEntryRepository entryRepository) {
		this.accounting = accounting;
		this.accountRepository = accountRepository;
		this.journalRepository = journalRepository;
		this.entryRepository = entryRepository;
	}

	JournalEntry post(UUID org, FinJournal journal, LocalDate date, String label, String currency, String sourceType,
			UUID sourceId, UUID actor, List<Posting> postings) {
		JournalEntry entry = new JournalEntry(org, journal, date, label, currency, actor);
		entry.setSource(sourceType, sourceId);

		List<JournalLine> lines = new ArrayList<>();
		for (Posting posting : postings) {
			if (posting.debit().signum() == 0 && posting.credit().signum() == 0) continue;
			JournalLine line = new JournalLine(posting.account(), posting.debit(), posting.credit(), posting.label());
			line.setAnalytics(posting.projectId(), null, null, null, posting.donorId(), null, posting.budgetLineId());
			lines.add(line);
		}
		entry.replaceLines(lines);
		entryRepository.save(entry);
		accounting.post(entry, actor);
		return entry;
	}

	FinAccount account(UUID org, String number) {
		return accountRepository.findByOrganizationIdAndNumber(org, number)
				.filter(FinAccount::isActive)
				.orElseThrow(() -> new ConflictException("Compte " + number
						+ " absent du plan comptable : installez le plan par défaut ou créez-le."));
	}

	FinJournal journal(UUID org, String code) {
		return journalRepository.findByOrganizationIdAndCode(org, code)
				.filter(FinJournal::isActive)
				.orElseThrow(() -> new ConflictException("Journal " + code + " absent : installez les journaux par défaut."));
	}
}
