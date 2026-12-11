// Entite JPA JournalLine : ligne d'ecriture, avec ses imputations analytique et budgetaire (M11).
package com.ong.se.finance.domain;

import java.math.BigDecimal;
import java.util.UUID;

import jakarta.persistence.*;

@Entity
@Table(name = "fin_journal_lines")
public class JournalLine {

	@Id private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "entry_id", nullable = false) private JournalEntry entry;
	@Column(name = "line_no", nullable = false) private short lineNo;
	@ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "account_id", nullable = false) private FinAccount account;
	@Column(nullable = false, precision = 19, scale = 2) private BigDecimal debit = BigDecimal.ZERO;
	@Column(nullable = false, precision = 19, scale = 2) private BigDecimal credit = BigDecimal.ZERO;
	@Column(length = 255) private String label;
	@Column(name = "project_id") private UUID projectId;
	@Column(name = "component_id") private UUID componentId;
	@Column(name = "subcomponent_id") private UUID subcomponentId;
	@Column(name = "activity_id") private UUID activityId;
	@Column(name = "donor_id") private UUID donorId;
	@Column(name = "zone_id") private UUID zoneId;
	@Column(name = "budget_line_id") private UUID budgetLineId;

	protected JournalLine() {}

	public JournalLine(FinAccount account, BigDecimal debit, BigDecimal credit, String label) {
		this.account = account;
		this.debit = debit == null ? BigDecimal.ZERO : debit;
		this.credit = credit == null ? BigDecimal.ZERO : credit;
		this.label = label;
	}

	@PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); }

	void attach(JournalEntry entry, short lineNo) {
		this.entry = entry;
		this.lineNo = lineNo;
	}

	/** Imputations analytique et budgetaire (recopiees telles quelles sur une extourne). */
	public void setAnalytics(UUID projectId, UUID componentId, UUID subcomponentId, UUID activityId, UUID donorId,
			UUID zoneId, UUID budgetLineId) {
		this.projectId = projectId;
		this.componentId = componentId;
		this.subcomponentId = subcomponentId;
		this.activityId = activityId;
		this.donorId = donorId;
		this.zoneId = zoneId;
		this.budgetLineId = budgetLineId;
	}

	/** Ligne inverse : debit et credit permutes, memes imputations. */
	public JournalLine reversed() {
		JournalLine copy = new JournalLine(account, credit, debit, label);
		copy.setAnalytics(projectId, componentId, subcomponentId, activityId, donorId, zoneId, budgetLineId);
		return copy;
	}

	public UUID getId() { return id; }
	public short getLineNo() { return lineNo; }
	public FinAccount getAccount() { return account; }
	public BigDecimal getDebit() { return debit; }
	public BigDecimal getCredit() { return credit; }
	public String getLabel() { return label; }
	public UUID getProjectId() { return projectId; }
	public UUID getComponentId() { return componentId; }
	public UUID getSubcomponentId() { return subcomponentId; }
	public UUID getActivityId() { return activityId; }
	public UUID getDonorId() { return donorId; }
	public UUID getZoneId() { return zoneId; }
	public UUID getBudgetLineId() { return budgetLineId; }
}
