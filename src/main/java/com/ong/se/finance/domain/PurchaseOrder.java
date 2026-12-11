// Entite JPA PurchaseOrder : bon de commande d'une depense (M11, lot 2).
package com.ong.se.finance.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "fin_purchase_orders")
public class PurchaseOrder {

	@Id private UUID id;
	@Column(name = "expense_id", nullable = false) private UUID expenseId;
	@Column(nullable = false, length = 30) private String number;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "supplier_id", nullable = false) private Supplier supplier;
	@Column(nullable = false) private BigDecimal amount;
	@Column(nullable = false, length = 3) private String currency;
	/** Lignes : [{designation, quantity, unitPrice, amount}]. */
	@Column(name = "lines_json", nullable = false, columnDefinition = "TEXT") private String linesJson = "[]";
	@Column(name = "prepared_by") private UUID preparedBy;
	@Column(name = "prepared_at", nullable = false) private Instant preparedAt;
	@Column(name = "signed_by") private UUID signedBy;
	@Column(name = "signed_at") private Instant signedAt;

	protected PurchaseOrder() {}

	public PurchaseOrder(UUID expenseId, String number, Supplier supplier, BigDecimal amount, String currency,
			String linesJson, UUID preparedBy) {
		this.expenseId = expenseId;
		this.number = number;
		this.supplier = supplier;
		this.amount = amount;
		this.currency = currency;
		this.linesJson = linesJson;
		this.preparedBy = preparedBy;
	}

	@PrePersist void prePersist() {
		if (id == null) id = UUID.randomUUID();
		if (preparedAt == null) preparedAt = Instant.now();
	}

	/** Remplace un bon non signe (nouvelle preparation). */
	public void replace(Supplier supplier, BigDecimal amount, String linesJson, UUID preparedBy) {
		this.supplier = supplier;
		this.amount = amount;
		this.linesJson = linesJson;
		this.preparedBy = preparedBy;
		this.preparedAt = Instant.now();
	}

	public void sign(UUID userId) { this.signedBy = userId; this.signedAt = Instant.now(); }
	public void unsign() { this.signedBy = null; this.signedAt = null; }
	public boolean isSigned() { return signedAt != null; }

	public UUID getId() { return id; }
	public UUID getExpenseId() { return expenseId; }
	public String getNumber() { return number; }
	public Supplier getSupplier() { return supplier; }
	public BigDecimal getAmount() { return amount; }
	public String getCurrency() { return currency; }
	public String getLinesJson() { return linesJson; }
	public UUID getPreparedBy() { return preparedBy; }
	public Instant getPreparedAt() { return preparedAt; }
	public UUID getSignedBy() { return signedBy; }
	public Instant getSignedAt() { return signedAt; }
}
