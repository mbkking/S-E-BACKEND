// DTO de la tresorerie M11 (lot 3) : comptes, virements, arretes de caisse, rapprochements.
package com.ong.se.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class TreasuryDtos {

	private TreasuryDtos() {
	}

	/** Compte bancaire ou caisse, avec son solde comptable dans sa devise. */
	public record TreasuryAccountView(UUID id, String type, String label, UUID accountId, String accountNumber,
			UUID journalId, String journalCode, UUID projectId, String currency, String bankName, String ibanMasked,
			boolean active, BigDecimal balance) {
	}

	public record TreasuryAccountRequest(@NotBlank String type, @NotBlank @Size(max = 160) String label,
			@Size(max = 3) String currency, UUID projectId, @Size(max = 120) String bankName, @Size(max = 40) String iban) {
	}

	public record TransferRequest(@NotNull UUID fromAccountId, @NotNull UUID toAccountId, @NotNull BigDecimal amount,
			LocalDate transferDate, @Size(max = 255) String label) {
	}

	public record TransferView(UUID id, UUID fromAccountId, String fromLabel, UUID toAccountId, String toLabel,
			BigDecimal amount, String currency, LocalDate transferDate, String label, String status, UUID requestedBy,
			UUID decidedBy, Instant decidedAt, String decisionComment, List<String> availableActions) {
	}

	public record DecisionRequest(Boolean approve, @Size(max = 5000) String comment) {
	}

	public record CashCountRequest(@NotNull BigDecimal countedBalance, LocalDate countedAt, @Size(max = 5000) String comment) {
	}

	public record CashCountView(UUID id, UUID treasuryAccountId, LocalDate countedAt, BigDecimal theoreticalBalance,
			BigDecimal countedBalance, BigDecimal difference, String comment, String status, UUID countedBy,
			UUID closedBy, Instant closedAt, List<String> availableActions) {
	}

	/** Ligne du compte bancaire candidate au pointage. */
	public record ReconciliationLine(UUID lineId, UUID entryId, String entryNumber, LocalDate entryDate, String label,
			BigDecimal debit, BigDecimal credit, boolean matched) {
	}

	public record ReconciliationRequest(@NotNull LocalDate statementDate, @NotNull BigDecimal statementBalance,
			List<UUID> matchedLineIds) {
	}

	/**
	 * {@code gap} = solde du releve - (solde comptable - operations non pointees) ; un
	 * rapprochement ne se valide qu'a ecart nul.
	 */
	public record ReconciliationView(UUID id, UUID treasuryAccountId, LocalDate statementDate,
			BigDecimal statementBalance, BigDecimal bookBalance, BigDecimal unmatchedBalance, BigDecimal gap,
			String status, UUID preparedBy, UUID validatedBy, Instant validatedAt, List<ReconciliationLine> lines,
			List<String> availableActions) {
	}
}
