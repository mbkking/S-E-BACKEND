// DTO de la chaine de la depense M11 (lot 2) : demandes, etapes, pieces et parametres.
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

/** Regroupe les DTO du lot 2. */
public final class ExpenseDtos {

	private ExpenseDtos() {
	}

	// Demande -----------------------------------------------------------------------------------

	/** Creation (DRAFT) et modification du brouillon. */
	public record ExpenseRequest(String kind, UUID projectId, UUID budgetLineId, @Size(max = 255) String object,
			@Size(max = 5000) String justification, BigDecimal estimatedAmount, @Size(max = 3) String currency,
			List<UUID> quoteDocumentIds, UUID supplierId, UUID activityId) {
	}

	// Etapes ------------------------------------------------------------------------------------

	/** Commentaire facultatif (visa, validation, ordre de paiement, solde) ; obligatoire au rejet. */
	public record CommentRequest(@Size(max = 5000) String comment) {
	}

	/**
	 * Paiement ou decaissement : TRANSFER, CHEQUE, CASH (MOBILE_MONEY desactive par defaut).
	 * Le compte de charge (classe 6 ou 2) est choisi ici. Bon de commande : la facture du
	 * fournisseur (numero, date, montant, piece) est saisie avec le paiement.
	 */
	public record PaymentRequest(@NotBlank String method, LocalDate paidAt, UUID proofDocumentId, UUID treasuryAccountId,
			@Size(max = 20) String accountNumber, @Size(max = 60) String supplierInvoiceNumber, LocalDate invoiceDate,
			BigDecimal invoiceAmount, UUID invoiceDocumentId) {
	}

	public record JustificationLineInput(@NotBlank @Size(max = 255) String label, @NotNull BigDecimal amount,
			@Size(max = 20) String accountNumber, UUID documentId) {
	}

	public record JustifyRequest(@NotEmpty @Size(max = 100) List<@Valid JustificationLineInput> lines,
			BigDecimal returnedAmount) {
	}

	// Vues --------------------------------------------------------------------------------------

	public record PurchaseOrderView(UUID id, String number, UUID supplierId, String supplierName, BigDecimal amount,
			String currency, String linesJson, UUID preparedBy, Instant preparedAt, UUID signedBy, Instant signedAt) {
	}

	public record DeliveryView(LocalDate receivedAt, UUID receivedBy, String note, List<UUID> documentIds) {
	}

	public record InvoiceView(String number, LocalDate invoiceDate, BigDecimal amount, UUID documentId,
			BigDecimal gapPercent, UUID entryId) {
	}

	public record PaymentView(String method, String journalCode, BigDecimal amount, LocalDate paidAt, UUID orderedBy,
			UUID executedBy, UUID proofDocumentId, UUID entryId) {
	}

	public record JustificationView(String linesJson, BigDecimal returnedAmount, UUID submittedBy,
			Instant submittedAt, UUID checkedBy) {
	}

	/**
	 * Une depense et ses pieces. {@code availableActions} : actions que l'utilisateur courant
	 * peut faire maintenant (etat, droits, R2, R3, R4) ; le front n'affiche que celles-ci.
	 */
	public record ExpenseView(UUID id, String reference, String kind, UUID projectId, UUID budgetLineId,
			String budgetLineCode, String object, String justification, BigDecimal estimatedAmount, BigDecimal amount,
			String currency, String status, UUID requestedBy, UUID supplierId, String supplierName, UUID accountId,
			String accountNumber, UUID componentId, UUID subcomponentId, UUID activityId, UUID donorId, UUID zoneId,
			List<UUID> quoteDocumentIds, boolean splitWarning, LocalDate dueJustificationAt, boolean overdue,
			UUID validatedBy, Instant validatedAt, Instant createdAt, Instant updatedAt, long version,
			PurchaseOrderView purchaseOrder, DeliveryView delivery, InvoiceView invoice, PaymentView payment,
			JustificationView justificationRecord, BigDecimal available, List<String> availableActions,
			String requestedByName, String validatedByName) {
	}

	public record ExpenseEventView(String action, String fromStatus, String toStatus, UUID actorId, String comment,
			List<UUID> documentIds, Instant occurredAt, String actorName) {
	}

	// Parametres et fournisseurs -----------------------------------------------------------------

	public record SettingsView(BigDecimal pettyExpenseCeiling, BigDecimal quotesRequiredAbove, int quotesRequiredCount,
			BigDecimal invoiceGapTolerancePercent, int pettyJustificationDays, int advanceJustificationDays,
			boolean cpEndorsementRequired, long version) {
	}

	public record SettingsRequest(BigDecimal pettyExpenseCeiling, BigDecimal quotesRequiredAbove,
			Integer quotesRequiredCount, BigDecimal invoiceGapTolerancePercent, Integer pettyJustificationDays,
			Integer advanceJustificationDays, Boolean cpEndorsementRequired) {
	}

	public record SupplierView(UUID id, String name, String taxId, String phone, String address, UUID accountId,
			String accountNumber, boolean active) {
	}

	public record SupplierRequest(@Size(max = 200) String name, @Size(max = 50) String taxId,
			@Size(max = 30) String phone, @Size(max = 255) String address, UUID accountId, Boolean active) {
	}
}
