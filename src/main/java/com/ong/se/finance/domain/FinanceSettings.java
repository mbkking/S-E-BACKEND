// Entite JPA FinanceSettings : parametres financiers d'une organisation (M11, specification 3.8).
package com.ong.se.finance.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "fin_settings")
public class FinanceSettings {

	@Id @Column(name = "organization_id") private UUID organizationId;
	@Column(name = "petty_expense_ceiling", nullable = false) private BigDecimal pettyExpenseCeiling = new BigDecimal("100000");
	@Column(name = "quotes_required_above", nullable = false) private BigDecimal quotesRequiredAbove = new BigDecimal("3000000");
	@Column(name = "quotes_required_count", nullable = false) private short quotesRequiredCount = 3;
	@Column(name = "invoice_gap_tolerance_percent", nullable = false) private BigDecimal invoiceGapTolerancePercent = new BigDecimal("5");
	@Column(name = "petty_justification_days", nullable = false) private short pettyJustificationDays = 2;
	@Column(name = "advance_justification_days", nullable = false) private short advanceJustificationDays = 7;
	@Column(name = "cp_endorsement_required", nullable = false) private boolean cpEndorsementRequired = true;
	@Column(name = "updated_at", nullable = false) private Instant updatedAt;
	@Version private long version;

	protected FinanceSettings() {}

	public FinanceSettings(UUID organizationId) {
		this.organizationId = organizationId;
	}

	@PrePersist @PreUpdate void touch() { updatedAt = Instant.now(); }

	public UUID getOrganizationId() { return organizationId; }
	public BigDecimal getPettyExpenseCeiling() { return pettyExpenseCeiling; }
	public void setPettyExpenseCeiling(BigDecimal value) { this.pettyExpenseCeiling = value; }
	public BigDecimal getQuotesRequiredAbove() { return quotesRequiredAbove; }
	public void setQuotesRequiredAbove(BigDecimal value) { this.quotesRequiredAbove = value; }
	public int getQuotesRequiredCount() { return quotesRequiredCount; }
	public void setQuotesRequiredCount(int value) { this.quotesRequiredCount = (short) value; }
	public BigDecimal getInvoiceGapTolerancePercent() { return invoiceGapTolerancePercent; }
	public void setInvoiceGapTolerancePercent(BigDecimal value) { this.invoiceGapTolerancePercent = value; }
	public int getPettyJustificationDays() { return pettyJustificationDays; }
	public void setPettyJustificationDays(int value) { this.pettyJustificationDays = (short) value; }
	public int getAdvanceJustificationDays() { return advanceJustificationDays; }
	public void setAdvanceJustificationDays(int value) { this.advanceJustificationDays = (short) value; }
	public boolean isCpEndorsementRequired() { return cpEndorsementRequired; }
	public void setCpEndorsementRequired(boolean value) { this.cpEndorsementRequired = value; }
	public long getVersion() { return version; }
}
