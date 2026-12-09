// Entite JPA FinanceExpense du module M1 Projets et programmes (chaine financiere lot 5A).
package com.ong.se.project.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "finance_expenses")
public class FinanceExpense {
	@Id
	private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private ProjectRef project;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "line_id", nullable = false)
	private BudgetLine line;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "activity_id")
	private ProjectActivity activity;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "commitment_id")
	private FinanceCommitment commitment;
	@Column(length = 60, nullable = false)
	private String reference;
	@Column(name = "date", nullable = false)
	private LocalDate date;
	@Column(length = 160, nullable = false)
	private String payee;
	@Column(columnDefinition = "TEXT")
	private String description;
	@Column(name = "amount", nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;
	@Column(length = 3, nullable = false)
	private String currency = "XOF";
	@Column(name = "evidence_url", length = 1500)
	private String evidenceUrl;
	@Column(columnDefinition = "TEXT")
	private String overrunReason;
	@Column(length = 20, nullable = false)
	private String status = "recorded";
	private UUID decidedBy;
	@Column(name = "decided_on")
	private Instant decidedOn;
	@Column(columnDefinition = "TEXT")
	private String decisionComment;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
	@Column(name = "version", nullable = false)
	private long version;
	private UUID createdBy;

	protected FinanceExpense() {
	}

	public FinanceExpense(ProjectRef project, BudgetLine line, ProjectActivity activity, FinanceCommitment commitment,
			String reference, LocalDate date, String payee, String description, BigDecimal amount, String currency,
			String evidenceUrl, String overrunReason, String status, UUID decidedBy, Instant decidedOn,
			String decisionComment, UUID createdBy) {
		this.project = project;
		this.line = line;
		this.activity = activity;
		this.commitment = commitment;
		this.reference = reference;
		this.date = date;
		this.payee = payee;
		this.description = description;
		this.amount = amount;
		this.currency = currency;
		this.evidenceUrl = evidenceUrl;
		this.overrunReason = overrunReason;
		this.status = status;
		this.decidedBy = decidedBy;
		this.decidedOn = decidedOn;
		this.decisionComment = decisionComment;
		this.createdBy = createdBy;
	}

	@PrePersist
	void prePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		Instant now = Instant.now();
		if (createdAt == null) {
			createdAt = now;
		}
		if (updatedAt == null) {
			updatedAt = createdAt;
		}
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public ProjectRef getProject() { return project; }
	public BudgetLine getLine() { return line; }
	public ProjectActivity getActivity() { return activity; }
	public FinanceCommitment getCommitment() { return commitment; }
	public String getReference() { return reference; }
	public void setReference(String reference) { this.reference = reference; }
	public LocalDate getDate() { return date; }
	public void setDate(LocalDate date) { this.date = date; }
	public String getPayee() { return payee; }
	public void setPayee(String payee) { this.payee = payee; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { this.currency = currency; }
	public String getEvidenceUrl() { return evidenceUrl; }
	public void setEvidenceUrl(String evidenceUrl) { this.evidenceUrl = evidenceUrl; }
	public String getOverrunReason() { return overrunReason; }
	public void setOverrunReason(String overrunReason) { this.overrunReason = overrunReason; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public UUID getDecidedBy() { return decidedBy; }
	public void setDecidedBy(UUID decidedBy) { this.decidedBy = decidedBy; }
	public Instant getDecidedOn() { return decidedOn; }
	public void setDecidedOn(Instant decidedOn) { this.decidedOn = decidedOn; }
	public String getDecisionComment() { return decisionComment; }
	public void setDecisionComment(String decisionComment) { this.decisionComment = decisionComment; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
	public void setVersion(long version) { this.version = version; }
	public UUID getCreatedBy() { return createdBy; }
	public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }
}
