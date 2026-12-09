// Entite JPA FinanceTranche du module M1 Projets et programmes (chaine financiere lot 5A).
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
@Table(name = "finance_tranches")
public class FinanceTranche {
	@Id
	private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "convention_id", nullable = false)
	private FinanceConvention convention;
	@Column(nullable = false, length = 120)
	private String label;
	@Column(name = "expected_date", nullable = false)
	private LocalDate expectedDate;
	@Column(name = "amount", nullable = false, precision = 19, scale = 2)
	private BigDecimal amount;
	@Column(name = "received_date")
	private LocalDate receivedDate;
	@Column(name = "sort_order", nullable = false)
	private int sortOrder;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
	@Column(name = "version", nullable = false)
	private long version;

	protected FinanceTranche() {
	}

	public FinanceTranche(FinanceConvention convention, String label, LocalDate expectedDate, BigDecimal amount,
			LocalDate receivedDate, int sortOrder) {
		this.convention = convention;
		this.label = label;
		this.expectedDate = expectedDate;
		this.amount = amount;
		this.receivedDate = receivedDate;
		this.sortOrder = sortOrder;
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
	public FinanceConvention getConvention() { return convention; }
	public String getLabel() { return label; }
	public void setLabel(String label) { this.label = label; }
	public LocalDate getExpectedDate() { return expectedDate; }
	public void setExpectedDate(LocalDate expectedDate) { this.expectedDate = expectedDate; }
	public BigDecimal getAmount() { return amount; }
	public void setAmount(BigDecimal amount) { this.amount = amount; }
	public LocalDate getReceivedDate() { return receivedDate; }
	public void setReceivedDate(LocalDate receivedDate) { this.receivedDate = receivedDate; }
	public int getSortOrder() { return sortOrder; }
	public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
	public void setVersion(long version) { this.version = version; }
}
