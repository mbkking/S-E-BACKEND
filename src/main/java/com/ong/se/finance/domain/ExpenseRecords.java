// Pieces d'une depense : service fait, facture, paiement, justification et trace (M11, lot 2).
package com.ong.se.finance.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.*;

/** Regroupe les entites simples rattachees a une depense, ecrites une fois puis lues. */
public final class ExpenseRecords {

	private ExpenseRecords() {
	}

	/** Service fait : bon de livraison ou proces-verbal de reception. */
	@Entity
	@Table(name = "fin_deliveries")
	public static class Delivery {
		@Id private UUID id;
		@Column(name = "expense_id", nullable = false) private UUID expenseId;
		@Column(name = "received_at", nullable = false) private LocalDate receivedAt;
		@Column(name = "received_by") private UUID receivedBy;
		@Column(columnDefinition = "TEXT") private String note;
		@Column(name = "document_ids", nullable = false, columnDefinition = "TEXT") private String documentIds = "[]";
		@Column(name = "created_at", nullable = false) private Instant createdAt;

		protected Delivery() {}

		public Delivery(UUID expenseId, LocalDate receivedAt, UUID receivedBy, String note, String documentIds) {
			this.expenseId = expenseId;
			this.receivedAt = receivedAt;
			this.receivedBy = receivedBy;
			this.note = note;
			this.documentIds = documentIds;
		}

		@PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = Instant.now(); }

		public UUID getId() { return id; }
		public LocalDate getReceivedAt() { return receivedAt; }
		public UUID getReceivedBy() { return receivedBy; }
		public String getNote() { return note; }
		public String getDocumentIds() { return documentIds; }
	}

	/** Facture fournisseur, rapprochee du bon de commande : sa saisie liquide la depense. */
	@Entity
	@Table(name = "fin_invoices")
	public static class Invoice {
		@Id private UUID id;
		@Column(name = "expense_id", nullable = false) private UUID expenseId;
		@Column(name = "supplier_id") private UUID supplierId;
		@Column(nullable = false, length = 60) private String number;
		@Column(name = "invoice_date", nullable = false) private LocalDate invoiceDate;
		@Column(nullable = false) private BigDecimal amount;
		@Column(name = "document_id") private UUID documentId;
		@Column(name = "gap_percent", nullable = false) private BigDecimal gapPercent = BigDecimal.ZERO;
		@Column(name = "entry_id") private UUID entryId;
		@Column(name = "recorded_by") private UUID recordedBy;
		@Column(name = "created_at", nullable = false) private Instant createdAt;

		protected Invoice() {}

		public Invoice(UUID expenseId, UUID supplierId, String number, LocalDate invoiceDate, BigDecimal amount,
				UUID documentId, BigDecimal gapPercent, UUID recordedBy) {
			this.expenseId = expenseId;
			this.supplierId = supplierId;
			this.number = number;
			this.invoiceDate = invoiceDate;
			this.amount = amount;
			this.documentId = documentId;
			this.gapPercent = gapPercent;
			this.recordedBy = recordedBy;
		}

		@PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = Instant.now(); }

		public void setEntryId(UUID entryId) { this.entryId = entryId; }
		public UUID getId() { return id; }
		public String getNumber() { return number; }
		public LocalDate getInvoiceDate() { return invoiceDate; }
		public BigDecimal getAmount() { return amount; }
		public UUID getDocumentId() { return documentId; }
		public BigDecimal getGapPercent() { return gapPercent; }
		public UUID getEntryId() { return entryId; }
	}

	/** Paiement (bon de commande) ou decaissement (petite depense, avance). */
	@Entity
	@Table(name = "fin_payments")
	public static class Payment {
		@Id private UUID id;
		@Column(name = "expense_id", nullable = false) private UUID expenseId;
		@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "journal_id", nullable = false) private FinJournal journal;
		@Column(nullable = false, length = 20) private String method;
		@Column(nullable = false) private BigDecimal amount;
		@Column(name = "paid_at", nullable = false) private LocalDate paidAt;
		@Column(name = "ordered_by") private UUID orderedBy;
		@Column(name = "executed_by") private UUID executedBy;
		@Column(name = "proof_document_id") private UUID proofDocumentId;
		@Column(name = "entry_id") private UUID entryId;
		@Column(name = "treasury_account_id") private UUID treasuryAccountId;
		@Column(name = "created_at", nullable = false) private Instant createdAt;

		protected Payment() {}

		public Payment(UUID expenseId, FinJournal journal, String method, BigDecimal amount, LocalDate paidAt,
				UUID orderedBy, UUID executedBy, UUID proofDocumentId) {
			this.expenseId = expenseId;
			this.journal = journal;
			this.method = method;
			this.amount = amount;
			this.paidAt = paidAt;
			this.orderedBy = orderedBy;
			this.executedBy = executedBy;
			this.proofDocumentId = proofDocumentId;
		}

		@PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = Instant.now(); }

		public void setEntryId(UUID entryId) { this.entryId = entryId; }
		public void setTreasuryAccountId(UUID treasuryAccountId) { this.treasuryAccountId = treasuryAccountId; }
		public UUID getTreasuryAccountId() { return treasuryAccountId; }
		public UUID getId() { return id; }
		public FinJournal getJournal() { return journal; }
		public String getMethod() { return method; }
		public BigDecimal getAmount() { return amount; }
		public LocalDate getPaidAt() { return paidAt; }
		public UUID getOrderedBy() { return orderedBy; }
		public UUID getExecutedBy() { return executedBy; }
		public UUID getProofDocumentId() { return proofDocumentId; }
		public UUID getEntryId() { return entryId; }
	}

	/** Pieces d'une petite depense ou d'une avance : lignes [{label, amount, accountNumber, documentId}]. */
	@Entity
	@Table(name = "fin_justifications")
	public static class Justification {
		@Id private UUID id;
		@Column(name = "expense_id", nullable = false) private UUID expenseId;
		@Column(name = "lines_json", nullable = false, columnDefinition = "TEXT") private String linesJson = "[]";
		@Column(name = "returned_amount", nullable = false) private BigDecimal returnedAmount = BigDecimal.ZERO;
		@Column(name = "submitted_by") private UUID submittedBy;
		@Column(name = "submitted_at", nullable = false) private Instant submittedAt;
		@Column(name = "checked_by") private UUID checkedBy;
		@Column(name = "checked_at") private Instant checkedAt;

		protected Justification() {}

		public Justification(UUID expenseId, String linesJson, BigDecimal returnedAmount, UUID submittedBy) {
			this.expenseId = expenseId;
			this.linesJson = linesJson;
			this.returnedAmount = returnedAmount;
			this.submittedBy = submittedBy;
		}

		@PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (submittedAt == null) submittedAt = Instant.now(); }

		/** Nouvelles pieces apres un renvoi : la justification est reprise. */
		public void replace(String linesJson, BigDecimal returnedAmount, UUID submittedBy) {
			this.linesJson = linesJson;
			this.returnedAmount = returnedAmount;
			this.submittedBy = submittedBy;
			this.submittedAt = Instant.now();
			this.checkedBy = null;
			this.checkedAt = null;
		}

		public void check(UUID userId) { this.checkedBy = userId; this.checkedAt = Instant.now(); }
		public UUID getId() { return id; }
		public String getLinesJson() { return linesJson; }
		public BigDecimal getReturnedAmount() { return returnedAmount; }
		public UUID getSubmittedBy() { return submittedBy; }
		public Instant getSubmittedAt() { return submittedAt; }
		public UUID getCheckedBy() { return checkedBy; }
	}

	/** Trace d'une etape (R11), jamais modifiee (declencheur V80). */
	@Entity
	@Table(name = "fin_expense_events")
	public static class Event {
		@Id private UUID id;
		@Column(name = "expense_id", nullable = false) private UUID expenseId;
		@Column(nullable = false, length = 40) private String action;
		@Column(name = "from_status", length = 30) private String fromStatus;
		@Column(name = "to_status", length = 30) private String toStatus;
		@Column(name = "actor_id") private UUID actorId;
		@Column(columnDefinition = "TEXT") private String comment;
		@Column(name = "document_ids", nullable = false, columnDefinition = "TEXT") private String documentIds = "[]";
		@Column(name = "occurred_at", nullable = false) private Instant occurredAt;

		protected Event() {}

		public Event(UUID expenseId, String action, String fromStatus, String toStatus, UUID actorId, String comment,
				String documentIds) {
			this.expenseId = expenseId;
			this.action = action;
			this.fromStatus = fromStatus;
			this.toStatus = toStatus;
			this.actorId = actorId;
			this.comment = comment;
			this.documentIds = documentIds;
		}

		@PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (occurredAt == null) occurredAt = Instant.now(); }

		public UUID getId() { return id; }
		public String getAction() { return action; }
		public String getFromStatus() { return fromStatus; }
		public String getToStatus() { return toStatus; }
		public UUID getActorId() { return actorId; }
		public String getComment() { return comment; }
		public String getDocumentIds() { return documentIds; }
		public Instant getOccurredAt() { return occurredAt; }
	}
}
