// Entite JPA FinanceReallocation du module M1 Projets et programmes (chaine financiere lot 5A).
package com.ong.se.project.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "finance_reallocations")
public class FinanceReallocation {
	@Id
	private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private ProjectRef project;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "from_line_id", nullable = false)
	private BudgetLine fromLine;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "to_line_id", nullable = false)
	private BudgetLine toLine;
	@Column(name = "amount", nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;
	@Column(columnDefinition = "TEXT", nullable = false)
	private String reason;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	@Column(name = "created_by")
	private UUID createdBy;

	protected FinanceReallocation() {
	}

	public FinanceReallocation(ProjectRef project, BudgetLine fromLine, BudgetLine toLine, BigDecimal amount, String reason) {
		this.project = project;
		this.fromLine = fromLine;
		this.toLine = toLine;
		this.amount = amount;
		this.reason = reason;
		this.createdAt = Instant.now();
	}

	@PrePersist
	void prePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
	}

	public UUID getId() { return id; }
	public ProjectRef getProject() { return project; }
	public BudgetLine getFromLine() { return fromLine; }
	public BudgetLine getToLine() { return toLine; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public String getReason() { return reason; }
	public void setReason(String reason) { this.reason = reason; }
	public Instant getCreatedAt() { return createdAt; }
	public UUID getCreatedBy() { return createdBy; }
	public void setCreatedBy(UUID createdBy) { this.createdBy = createdBy; }
}
