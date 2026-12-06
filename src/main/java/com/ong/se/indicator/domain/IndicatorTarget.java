// Entite JPA IndicatorTarget du module M3.
package com.ong.se.indicator.domain;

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
import jakarta.persistence.Version;

@Entity
@Table(name = "indicator_targets")
public class IndicatorTarget {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "indicator_id", nullable = false)
	private Indicator indicator;

	@Column(name = "period_type", nullable = false, length = 20)
	private String periodType;

	@Column(name = "period_start", nullable = false)
	private LocalDate periodStart;

	@Column(name = "period_end", nullable = false)
	private LocalDate periodEnd;

	@Column(name = "target_value", nullable = false, precision = 19, scale = 4)
	private BigDecimal targetValue;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "disaggregation_id")
	private IndicatorDisaggregation disaggregation;

	@Column(name = "disaggregation_value", length = 100)
	private String disaggregationValue;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(nullable = false)
	private long version;

	protected IndicatorTarget() {
	}

	public IndicatorTarget(Indicator indicator, String periodType, LocalDate periodStart, LocalDate periodEnd,
			BigDecimal targetValue) {
		this.indicator = indicator;
		this.periodType = periodType;
		this.periodStart = periodStart;
		this.periodEnd = periodEnd;
		this.targetValue = targetValue;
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
	public Indicator getIndicator() { return indicator; }
	public String getPeriodType() { return periodType; }
	public void setPeriodType(String periodType) { this.periodType = periodType; }
	public LocalDate getPeriodStart() { return periodStart; }
	public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
	public LocalDate getPeriodEnd() { return periodEnd; }
	public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
	public BigDecimal getTargetValue() { return targetValue; }
	public void setTargetValue(BigDecimal targetValue) { this.targetValue = targetValue; }
	public IndicatorDisaggregation getDisaggregation() { return disaggregation; }
	public void setDisaggregation(IndicatorDisaggregation disaggregation) { this.disaggregation = disaggregation; }
	public String getDisaggregationValue() { return disaggregationValue; }
	public void setDisaggregationValue(String disaggregationValue) { this.disaggregationValue = disaggregationValue; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
}
