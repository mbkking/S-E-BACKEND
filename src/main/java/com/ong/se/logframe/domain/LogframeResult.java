// Entite JPA LogframeResult du module M2.
package com.ong.se.logframe.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.ong.se.identity.domain.User;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectObjective;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "logframe_results")
public class LogframeResult {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "logframe_id", nullable = false)
	private Logframe logframe;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "parent_result_id")
	private LogframeResult parentResult;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private LogframeResultLevel level;

	@Column(length = 50)
	private String code;

	@Column(nullable = false, length = 500)
	private String title;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(name = "sort_order", nullable = false)
	private int sortOrder;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "manager_id")
	private User manager;

	@Column(name = "start_date")
	private LocalDate startDate;

	@Column(name = "end_date")
	private LocalDate endDate;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private LogframeResultStatus status = LogframeResultStatus.PLANIFIE;

	@Column(name = "verification_sources", columnDefinition = "TEXT")
	private String verificationSources;

	@ManyToMany
	@JoinTable(name = "logframe_result_activities",
			joinColumns = @JoinColumn(name = "result_id"),
			inverseJoinColumns = @JoinColumn(name = "activity_id"))
	private Set<ProjectActivity> activities = new HashSet<>();

	@ManyToMany
	@JoinTable(name = "logframe_result_objectives",
			joinColumns = @JoinColumn(name = "result_id"),
			inverseJoinColumns = @JoinColumn(name = "objective_id"))
	private Set<ProjectObjective> objectives = new HashSet<>();

	@ElementCollection
	@CollectionTable(name = "logframe_result_indicators", joinColumns = @JoinColumn(name = "result_id"))
	@Column(name = "indicator_id")
	private Set<UUID> indicatorIds = new HashSet<>();

	@ElementCollection
	@CollectionTable(name = "logframe_result_risks", joinColumns = @JoinColumn(name = "result_id"))
	@Column(name = "risk_id")
	private Set<UUID> riskIds = new HashSet<>();

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected LogframeResult() {
	}

	public LogframeResult(Logframe logframe, LogframeResultLevel level, String title) {
		this.logframe = logframe;
		this.level = level;
		this.title = title;
	}

	@PrePersist
	void prePersist() {
		if (id == null) id = UUID.randomUUID();
		Instant now = Instant.now();
		if (createdAt == null) createdAt = now;
		if (updatedAt == null) updatedAt = createdAt;
		if (status == null) status = LogframeResultStatus.PLANIFIE;
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public Logframe getLogframe() { return logframe; }
	public LogframeResult getParentResult() { return parentResult; }
	public void setParentResult(LogframeResult parentResult) { this.parentResult = parentResult; }
	public LogframeResultLevel getLevel() { return level; }
	public void setLevel(LogframeResultLevel level) { this.level = level; }
	public String getCode() { return code; }
	public void setCode(String code) { this.code = code; }
	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public int getSortOrder() { return sortOrder; }
	public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
	public User getManager() { return manager; }
	public void setManager(User manager) { this.manager = manager; }
	public LocalDate getStartDate() { return startDate; }
	public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
	public LocalDate getEndDate() { return endDate; }
	public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
	public LogframeResultStatus getStatus() { return status; }
	public void setStatus(LogframeResultStatus status) { this.status = status; }
	public String getVerificationSources() { return verificationSources; }
	public void setVerificationSources(String verificationSources) { this.verificationSources = verificationSources; }
	public Set<ProjectActivity> getActivities() { return activities; }
	public Set<ProjectObjective> getObjectives() { return objectives; }
	public Set<UUID> getIndicatorIds() { return indicatorIds; }
	public Set<UUID> getRiskIds() { return riskIds; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
}
