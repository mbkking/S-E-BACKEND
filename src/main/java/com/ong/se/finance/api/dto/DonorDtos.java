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
			@Size(max = 5000) String eligibilityRules, @NotEmpty @Size(max = 24) List<@Valid TrancheInput> tranches,
			@Size(max = 20) List<UUID> documentIds) {
	}

	/**
	 * Saisie d'une convention : {@code budget} du projet (plafond), {@code agreed} deja sous
	 * convention, {@code remaining} disponible ; le reste, des valeurs proposees.
	 */
	public record AgreementDefaults(UUID projectId, String currency, BigDecimal budget, BigDecimal agreed,
			BigDecimal remaining, LocalDate projectStart, LocalDate projectEnd, int existingAgreements,
			UUID donorId, String reference, LocalDate startDate, LocalDate endDate, String eligibilityRules) {
	}

	/** Pieces de la convention : convention signee, budget annexe, avenants. */
	public record DocumentsRequest(@NotNull @Size(max = 20) List<UUID> documentIds) {
	}

	/** Demande de tranche : periode justifiee, note au bailleur, pieces en plus (rapport narratif...). */
	public record FundRequestInput(@NotNull LocalDate from, @NotNull LocalDate to, @Size(max = 5000) String note,
			@Size(max = 20) List<UUID> documentIds) {
	}

	public record SendRequest(LocalDate sentAt) {
	}

	/**
	 * {@code requestStatus} : null (pas de demande), PREPARED (dossier monte), SENT (envoye au
	 * bailleur) ; la reception des fonds clot la demande.
	 */
	public record TrancheView(UUID id, String label, BigDecimal expectedAmount, LocalDate expectedDate,
			BigDecimal receivedAmount, LocalDate receivedAt, UUID treasuryAccountId, UUID journalEntryId, boolean late,
			String requestStatus, LocalDate requestFrom, LocalDate requestTo, String requestNote,
			List<UUID> requestDocumentIds, java.time.Instant requestedAt, UUID requestedBy, LocalDate sentAt, UUID sentBy) {
	}

	public record AgreementView(UUID id, UUID projectId, UUID donorId, String donorName, String reference, BigDecimal amount,
			String currency, LocalDate startDate, LocalDate endDate, String eligibilityRules, BigDecimal received,
			List<TrancheView> tranches, List<UUID> documentIds) {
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

	/** Depense payee sur la periode, avec ses pieces (devis, facture, preuve de paiement). */
	public record DossierExpense(UUID id, String reference, String object, String activityCode, String activityName,
			String budgetLineCode, String accountNumber, String supplierName, String invoiceNumber, LocalDate paidAt,
			BigDecimal amount, List<UUID> documentIds) {
	}

	/** Avancement d'une activite du projet a la fin de la periode. */
	public record DossierActivity(UUID id, String code, String name, String status, BigDecimal plannedBudget,
			BigDecimal spent, BigDecimal plannedQuantity, BigDecimal achievedQuantity, String unit) {
	}

	/** Dossier d'une demande de tranche : rapport financier, depenses et pieces, activites. */
	public record TrancheDossier(AgreementView agreement, TrancheView tranche, FinancialReport report,
			List<DossierExpense> expenses, BigDecimal expensesTotal, List<DossierActivity> activities) {
	}
}
