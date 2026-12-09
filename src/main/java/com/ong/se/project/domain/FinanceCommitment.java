// Entite JPA FinanceCommitment du module M1 Projets et programmes (chaine financiere lot 5A).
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
@Table(name = "finance_commitments")
public class FinanceCommitment {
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
	@Column(length = 40, nullable = false)
	private String reference;
	@Column(length = 160, nullable = false)
	private String supplier;
	@Column(columnDefinition = "TEXT")
	private String description;
	@Column(name = "amount", nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;
	@Column(name = "date", nullable = false)
	private LocalDate date;
	@Column(length = 20, nullable = false)
	private String status = "open";
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
	@Column(name = "version", nullable = false)
	private long version;
	private UUID createdBy;

	protected FinanceCommitment() {
	}

	public FinanceCommitment(ProjectRef project, BudgetLine line, ProjectActivity activity, String reference,
			String supplier, String description, BigDecimal amount, LocalDate date) {
		this.project = project;
		this.line = line;
		this.activity = activity;
		this.reference = reference;
		this.supplier = supplier;
		this.description = description;
		this.amount = amount;
		this.date = date;
		this.status = "open";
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
	public String getReference() { return reference; }
	public void setReference(String reference) { this.reference = reference; }
	public String getSupplier() { return supplier; }
	public void setSupplier(String supplier) { this.supplier = supplier; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public LocalDate getDate() { return date; }
	public void setDate(LocalDate date) { this.date = date; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
	public void setVersion(long version) { this.version = version; }
	public UUID getCreatedBy() { return createdBy; }
	public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }
}
