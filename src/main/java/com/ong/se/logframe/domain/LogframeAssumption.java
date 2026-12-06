// Entite JPA LogframeAssumption du module M2.
package com.ong.se.logframe.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "logframe_assumptions")
public class LogframeAssumption {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "result_id", nullable = false)
	private LogframeResult result;

	@Column(nullable = false, columnDefinition = "TEXT")
	private String description;

	@Enumerated(EnumType.STRING)
	@Column(name = "assumption_type", nullable = false, length = 30)
	private LogframeAssumptionType assumptionType = LogframeAssumptionType.HYPOTHESIS;

	@Column(length = 20)
	private String likelihood;

	@Column(name = "impact_level", length = 20)
	private String impactLevel;

	@Column(name = "monitoring_plan", columnDefinition = "TEXT")
	private String monitoringPlan;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected LogframeAssumption() {
	}

	public LogframeAssumption(LogframeResult result, String description) {
		this.result = result;
		this.description = description;
	}

	@PrePersist
	void prePersist() {
		if (id == null) id = UUID.randomUUID();
		Instant now = Instant.now();
		if (createdAt == null) createdAt = now;
		if (updatedAt == null) updatedAt = createdAt;
		if (assumptionType == null) assumptionType = LogframeAssumptionType.HYPOTHESIS;
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public LogframeResult getResult() { return result; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public LogframeAssumptionType getAssumptionType() { return assumptionType; }
	public void setAssumptionType(LogframeAssumptionType assumptionType) { this.assumptionType = assumptionType; }
	public String getLikelihood() { return likelihood; }
	public void setLikelihood(String likelihood) { this.likelihood = likelihood; }
	public String getImpactLevel() { return impactLevel; }
	public void setImpactLevel(String impactLevel) { this.impactLevel = impactLevel; }
	public String getMonitoringPlan() { return monitoringPlan; }
	public void setMonitoringPlan(String monitoringPlan) { this.monitoringPlan = monitoringPlan; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
}
