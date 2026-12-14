// Entite JPA Expense : demande de depense, quel que soit le circuit (M11, lot 2).
package com.ong.se.finance.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "fin_expenses")
public class Expense {

	/** Circuits de la specification (section 4). */
	public enum Kind { PURCHASE_ORDER, PETTY, ADVANCE }

	public enum Status {
		DRAFT, SUBMITTED, IMPUTED, CHECKED, COMMITTED, ENDORSED, VALIDATED, DELIVERED, LIQUIDATED,
		PAYMENT_ORDERED, PAID, DISBURSED, JUSTIFIED, CHECKED_JUSTIFICATION, CLOSED, SETTLED, CANCELLED
	}

	@Id private UUID id;
	@Column(name = "organization_id", nullable = false) private UUID organizationId;
	@Column(nullable = false, length = 30) private String reference;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Kind kind;
	@Column(name = "project_id", nullable = false) private UUID projectId;
	@Column(name = "budget_line_id", nullable = false) private UUID budgetLineId;
	@Column(nullable = false, length = 255) private String object;
	@Column(columnDefinition = "TEXT") private String justification;
	@Column(name = "estimated_amount", nullable = false) private BigDecimal estimatedAmount;
	private BigDecimal amount;
	@Column(nullable = false, length = 3) private String currency;
	@Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private Status status = Status.DRAFT;
	@Column(name = "requested_by", nullable = false) private UUID requestedBy;
	@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "supplier_id") private Supplier supplier;
	@ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "account_id") private FinAccount account;
	@Column(name = "component_id") private UUID componentId;
	@Column(name = "subcomponent_id") private UUID subcomponentId;
	@Column(name = "activity_id") private UUID activityId;
	@Column(name = "donor_id") private UUID donorId;
	@Column(name = "zone_id") private UUID zoneId;
	@Column(name = "quote_document_ids", nullable = false, columnDefinition = "TEXT") private String quoteDocumentIds = "[]";
	@Column(name = "split_warning", nullable = false) private boolean splitWarning;
	@Column(name = "due_justification_at") private LocalDate dueJustificationAt;
	@Column(name = "imputed_by") private UUID imputedBy;
	@Column(name = "checked_by") private UUID checkedBy;
	@Column(name = "validated_by") private UUID validatedBy;
	@Column(name = "validated_at") private Instant validatedAt;
	@Column(name = "payment_ordered_by") private UUID paymentOrderedBy;
	@Column(name = "paid_by") private UUID paidBy;
	@Column(name = "created_at", nullable = false) private Instant createdAt;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Version private long version;

	protected Expense() {}

	public Expense(UUID organizationId, String reference, Kind kind, UUID projectId, UUID budgetLineId, UUID requestedBy) {
		this.organizationId = organizationId;
		this.reference = reference;
		this.kind = kind;
		this.projectId = projectId;
		this.budgetLineId = budgetLineId;
		this.requestedBy = requestedBy;
	}

	@PrePersist void prePersist() {
		if (id == null) id = UUID.randomUUID();
		Instant now = Instant.now();
		if (createdAt == null) createdAt = now;
		updatedAt = now;
	}

	@PreUpdate void preUpdate() { updatedAt = Instant.now(); }

	/** Montant engage ou decaisse, a defaut le montant estime. */
	public BigDecimal effectiveAmount() {
		return amount != null ? amount : estimatedAmount;
	}

	public void setImputation(FinAccount account, UUID componentId, UUID subcomponentId, UUID activityId, UUID donorId,
			UUID zoneId) {
		this.account = account;
		this.componentId = componentId;
		this.subcomponentId = subcomponentId;
		this.activityId = activityId;
		this.donorId = donorId;
		this.zoneId = zoneId;
	}

	/** Retour au demandeur (R10) : les decisions intermediaires sont effacees. */
	public void resetDecisions() {
		this.checkedBy = null;
		this.validatedBy = null;
		this.validatedAt = null;
		this.paymentOrderedBy = null;
	}

	public UUID getId() { return id; }
	public UUID getOrganizationId() { return organizationId; }
	public String getReference() { return reference; }
	public Kind getKind() { return kind; }
	public UUID getProjectId() { return projectId; }
	public UUID getBudgetLineId() { return budgetLineId; }
	public void setBudgetLineId(UUID budgetLineId) { this.budgetLineId = budgetLineId; }
	public String getObject() { return object; }
	public void setObject(String object) { this.object = object; }
	public String getJustification() { return justification; }
	public void setJustification(String justification) { this.justification = justification; }
	public BigDecimal getEstimatedAmount() { return estimatedAmount; }
	public void setEstimatedAmount(BigDecimal estimatedAmount) { this.estimatedAmount = estimatedAmount; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { this.currency = currency; }
	public Status getStatus() { return status; }
	public void setStatus(Status status) { this.status = status; }
	public UUID getRequestedBy() { return requestedBy; }
	public Supplier getSupplier() { return supplier; }
	public void setSupplier(Supplier supplier) { this.supplier = supplier; }
	public FinAccount getAccount() { return account; }
	public UUID getComponentId() { return componentId; }
	public UUID getSubcomponentId() { return subcomponentId; }
	public UUID getActivityId() { return activityId; }
	public UUID getDonorId() { return donorId; }
	public UUID getZoneId() { return zoneId; }
	public String getQuoteDocumentIds() { return quoteDocumentIds; }
	public void setQuoteDocumentIds(String quoteDocumentIds) { this.quoteDocumentIds = quoteDocumentIds; }
	public boolean isSplitWarning() { return splitWarning; }
	public void setSplitWarning(boolean splitWarning) { this.splitWarning = splitWarning; }
	public LocalDate getDueJustificationAt() { return dueJustificationAt; }
	public void setDueJustificationAt(LocalDate dueJustificationAt) { this.dueJustificationAt = dueJustificationAt; }
	public UUID getImputedBy() { return imputedBy; }
	public void setImputedBy(UUID imputedBy) { this.imputedBy = imputedBy; }
	public UUID getCheckedBy() { return checkedBy; }
	public void setCheckedBy(UUID checkedBy) { this.checkedBy = checkedBy; }
	public UUID getValidatedBy() { return validatedBy; }
	public Instant getValidatedAt() { return validatedAt; }
	public void validate(UUID userId) { this.validatedBy = userId; this.validatedAt = Instant.now(); }
	public UUID getPaymentOrderedBy() { return paymentOrderedBy; }
	public void setPaymentOrderedBy(UUID paymentOrderedBy) { this.paymentOrderedBy = paymentOrderedBy; }
	public UUID getPaidBy() { return paidBy; }
	public void setPaidBy(UUID paidBy) { this.paidBy = paidBy; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
}
