// DTO des bailleurs M11 (lot 4) : conventions, tranches, situation des fonds, rapport financier.
package com.ong.se.finance.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class DonorDtos {

	private DonorDtos() {
	}

	public record TrancheInput(@NotBlank @Size(max = 120) String label, @NotNull BigDecimal expectedAmount,
			@NotNull LocalDate expectedDate) {
	}

	public record AgreementRequest(@NotNull UUID projectId, @NotNull UUID donorId, @NotBlank @Size(max = 80) String reference,
			@NotNull BigDecimal amount, @Size(max = 3) String currency, @NotNull LocalDate startDate, @NotNull LocalDate endDate,
			@Size(max = 5000) String eligibilityRules, @NotEmpty @Size(max = 24) List<@Valid TrancheInput> tranches) {
	}

	public record TrancheView(UUID id, String label, BigDecimal expectedAmount, LocalDate expectedDate,
			BigDecimal receivedAmount, LocalDate receivedAt, UUID treasuryAccountId, UUID journalEntryId, boolean late) {
	}

	public record AgreementView(UUID id, UUID projectId, UUID donorId, String donorName, String reference, BigDecimal amount,
			String currency, LocalDate startDate, LocalDate endDate, String eligibilityRules, BigDecimal received,
			List<TrancheView> tranches) {
	}

	public record ReceiveRequest(@NotNull UUID treasuryAccountId, LocalDate receivedAt, BigDecimal receivedAmount) {
	}

	/** {@code consistent} : solde a justifier = tresorerie du projet (sinon : erreur a chercher avant tout rapport). */
	public record FundsStatement(UUID agreementId, String currency, LocalDate asOf, BigDecimal received,
			BigDecimal justifiedExpenses, BigDecimal balance, BigDecimal bank, BigDecimal cash, BigDecimal treasury,
			boolean consistent) {
	}

	public record ReportLine(String code, String label, BigDecimal budget, BigDecimal spentInPeriod,
			BigDecimal spentToDate, BigDecimal available, BigDecimal rate) {
	}

	public record FinancialReport(AgreementView agreement, LocalDate from, LocalDate to, List<ReportLine> lines,
			BigDecimal totalBudget, BigDecimal totalSpentInPeriod, BigDecimal totalSpentToDate, FundsStatement funds) {
	}
}
