// Entite JPA Indicator du module M3.
package com.ong.se.indicator.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.ong.se.identity.domain.User;
import com.ong.se.project.domain.ProjectRef;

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
import jakarta.persistence.Version;

@Entity
@Table(name = "indicators")
public class Indicator {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private ProjectRef project;

	@Column(nullable = false, length = 50)
	private String code;

	@Column(nullable = false, length = 255)
	private String title;

	@Column(columnDefinition = "TEXT")
	private String definition;

	@Column(name = "indicator_type", length = 30)
	private String type;

	@Column(length = 30)
	private String level;

	@Column(length = 50)
	private String unit;

	@Column(precision = 19, scale = 4)
	private BigDecimal baseline;

	@Column(name = "baseline_date")
	private LocalDate baselineDate;

	@Column(length = 30)
	private String frequency;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private IndicatorDirection direction = IndicatorDirection.INCREASE;

	@Column(name = "calculation_method", nullable = false, length = 50)
	private String calculationMethod = "SUM_VALIDATED";

	@Column(name = "calculation_version", nullable = false)
	private int calculationVersion = 1;

	@Column(length = 255)
	private String source;

	@Column(name = "means_of_verification", length = 500)
	private String meansOfVerification;

	/** MANUAL, BENEFICIARIES ou ACTIVITY_PROGRESS : d'où vient la valeur réalisée. */
	@Column(name = "data_source", nullable = false, length = 30)
	private String dataSource = "MANUAL";

	@Column(name = "source_activity_id")
	private UUID sourceActivityId;

	@Column(name = "source_intervention_type", length = 100)
	private String sourceInterventionType;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "manager_id")
	private User manager;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private IndicatorStatus status = IndicatorStatus.ACTIVE;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(nullable = false)
	private long version;

	protected Indicator() {
	}

	public Indicator(ProjectRef project, String code, String title) {
		this.project = project;
		this.code = code;
		this.title = title;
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
		if (status == null) {
			status = active ? IndicatorStatus.ACTIVE : IndicatorStatus.INACTIVE;
		}
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public ProjectRef getProject() { return project; }
	public String getCode() { return code; }
	public void setCode(String code) { this.code = code; }
	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public String getDefinition() { return definition; }
	public void setDefinition(String definition) { this.definition = definition; }
	public String getType() { return type; }
	public void setType(String type) { this.type = type; }
	public String getLevel() { return level; }
	public void setLevel(String level) { this.level = level; }
	public String getUnit() { return unit; }
	public void setUnit(String unit) { this.unit = unit; }
	public BigDecimal getBaseline() { return baseline; }
	public void setBaseline(BigDecimal baseline) { this.baseline = baseline; }
	public LocalDate getBaselineDate() { return baselineDate; }
	public void setBaselineDate(LocalDate baselineDate) { this.baselineDate = baselineDate; }
	public String getFrequency() { return frequency; }
	public void setFrequency(String frequency) { this.frequency = frequency; }
	public IndicatorDirection getDirection() { return direction; }
	public void setDirection(IndicatorDirection direction) { this.direction = direction; }
	public String getCalculationMethod() { return calculationMethod; }
	public void setCalculationMethod(String calculationMethod) { this.calculationMethod = calculationMethod; }
	public int getCalculationVersion() { return calculationVersion; }
	public void setCalculationVersion(int calculationVersion) { this.calculationVersion = calculationVersion; }
	public String getSource() { return source; }
	public void setSource(String source) { this.source = source; }
	public String getDataSource() { return dataSource; }
	public void setDataSource(String dataSource) { this.dataSource = dataSource; }
	public UUID getSourceActivityId() { return sourceActivityId; }
	public void setSourceActivityId(UUID sourceActivityId) { this.sourceActivityId = sourceActivityId; }
	public String getSourceInterventionType() { return sourceInterventionType; }
	public void setSourceInterventionType(String sourceInterventionType) { this.sourceInterventionType = sourceInterventionType; }
	/** Valeur calculée par le système : aucune mesure saisie n'est acceptée. */
	public boolean isAutomatic() { return !"MANUAL".equals(dataSource); }
	public String getMeansOfVerification() { return meansOfVerification; }
	public void setMeansOfVerification(String meansOfVerification) { this.meansOfVerification = meansOfVerification; }
	public User getManager() { return manager; }
	public void setManager(User manager) { this.manager = manager; }
	public IndicatorStatus getStatus() { return status; }
	public void setStatus(IndicatorStatus status) {
		this.status = status;
		this.active = status == IndicatorStatus.ACTIVE;
	}
	public boolean isActive() { return active; }
	public void setActive(boolean active) {
		this.active = active;
		this.status = active ? IndicatorStatus.ACTIVE : IndicatorStatus.INACTIVE;
	}
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
}
