// DTO du socle comptable M11 (lot 1) : comptes, journaux, periodes, ecritures et etats.
package com.ong.se.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Regroupe les DTO du lot 1 : un seul fichier, des types courts et lies entre eux. */
public final class AccountingDtos {

	private AccountingDtos() {
	}

	// Plan de comptes -----------------------------------------------------------------------

	public record AccountView(UUID id, String number, String label, int accountClass, String parentNumber,
			String kind, boolean reference, boolean active) {
	}

	/** Creation : number et label ; modification : label et active seulement. */
	public record AccountRequest(@Size(max = 20) String number, @Size(max = 255) String label, Boolean active) {
	}

	// Journaux ---------------------------------------------------------------------------------

	public record JournalView(UUID id, String code, String label, String type, int nextNumber, boolean active) {
	}

	public record JournalRequest(@NotBlank @Size(max = 10) String code, @NotBlank @Size(max = 100) String label,
			@NotBlank String type) {
	}

	// Periodes ---------------------------------------------------------------------------------

	public record PeriodView(UUID id, int year, int month, String status, Instant closedAt, UUID closedBy) {
	}

	// Ecritures --------------------------------------------------------------------------------

	/**
	 * Une ligne : un compte (par identifiant ou par numero), un montant au debit OU au credit,
	 * et les imputations analytique et budgetaire facultatives.
	 */
	public record LineInput(UUID accountId, @Size(max = 20) String accountNumber, BigDecimal debit,
			BigDecimal credit, @Size(max = 255) String label, UUID projectId, UUID componentId,
			UUID subcomponentId, UUID activityId, UUID donorId, UUID zoneId, UUID budgetLineId) {
	}

	public record EntryRequest(@NotNull UUID journalId, @NotNull LocalDate entryDate,
			@NotBlank @Size(max = 255) String label, @Size(max = 3) String currency, List<UUID> documentIds,
			@NotEmpty @Size(min = 2, max = 200) List<@Valid LineInput> lines) {
	}

	public record ReverseRequest(LocalDate entryDate, @Size(max = 255) String label) {
	}

	public record LineView(int lineNo, UUID accountId, String accountNumber, String accountLabel,
			BigDecimal debit, BigDecimal credit, String label, UUID projectId, UUID componentId,
			UUID subcomponentId, UUID activityId, UUID donorId, UUID zoneId, UUID budgetLineId) {
	}

	/** {@code availableActions} : actions permises a l'utilisateur courant (POST, REVERSE, DELETE). */
	public record EntryView(UUID id, UUID journalId, String journalCode, String number, LocalDate entryDate,
			String label, String currency, String sourceType, UUID sourceId, String status, UUID reversalOf,
			UUID reversedBy, BigDecimal totalDebit, BigDecimal totalCredit, List<UUID> documentIds,
			UUID createdBy, Instant createdAt, UUID postedBy, Instant postedAt, long version, List<LineView> lines,
			List<String> availableActions) {
	}

	// Etats ------------------------------------------------------------------------------------

	/** Mouvement du grand livre, avec le solde cumule du compte dans sa devise. */
	public record LedgerMovement(UUID entryId, String entryNumber, LocalDate entryDate, String journalCode,
			String label, BigDecimal debit, BigDecimal credit, BigDecimal balance, UUID projectId) {
	}

	public record LedgerAccount(String accountNumber, String accountLabel, String currency,
			BigDecimal openingBalance, BigDecimal totalDebit, BigDecimal totalCredit, BigDecimal closingBalance,
			List<LedgerMovement> movements) {
	}

	/** Ligne de balance : soldes d'ouverture, mouvements de la periode et soldes de cloture. */
	public record TrialBalanceRow(String accountNumber, String accountLabel, int accountClass, String currency,
			BigDecimal openingDebit, BigDecimal openingCredit, BigDecimal periodDebit, BigDecimal periodCredit,
			BigDecimal closingDebit, BigDecimal closingCredit) {
	}

	/** Totaux par devise : deux devises ne sont jamais additionnees (R9). */
	public record TrialBalanceTotal(String currency, BigDecimal openingDebit, BigDecimal openingCredit,
			BigDecimal periodDebit, BigDecimal periodCredit, BigDecimal closingDebit, BigDecimal closingCredit) {
	}

	public record TrialBalance(LocalDate from, LocalDate to, UUID projectId, List<TrialBalanceRow> rows,
			List<TrialBalanceTotal> totals) {
	}
}
