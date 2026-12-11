package com.ong.se.project.domain;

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
@Table(name = "project_incidents")
public class ProjectIncident {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private ProjectRef project;

	@Column(length = 50)
	private String code;

	@Column(nullable = false, length = 255)
	private String title;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(length = 60)
	private String category;

	@Column(nullable = false, length = 30)
	private String severity = "MEDIUM";

	@Column(nullable = false, length = 30)
	private String status = "OPEN";

	@Column(length = 30)
	private String impact;

	@Column(name = "incident_date")
	private LocalDate incidentDate;

	@Column(name = "detected_at")
	private Instant detectedAt;

	@Column(name = "due_date")
	private LocalDate dueDate;

	@Column(name = "reported_by")
	private UUID reportedBy;

	@Column(name = "owner_user_id")
	private UUID ownerUserId;

	@Column(name = "resolved_at")
	private Instant resolvedAt;

	@Column(name = "closed_at")
	private Instant closedAt;

	@Column(columnDefinition = "TEXT")
	private String resolution;

	@Column(name = "linked_risk_id")
	private UUID linkedRiskId;

	@Column(name = "linked_activity_id")
	private UUID linkedActivityId;

	@Column(name = "linked_corrective_action_id")
	private UUID linkedCorrectiveActionId;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected ProjectIncident() {
	}

	public ProjectIncident(ProjectRef project, String title) {
		this.project = project;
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
			updatedAt = now;
		}
		if (severity == null || severity.isBlank()) {
			severity = "MEDIUM";
		}
		if (status == null || status.isBlank()) {
			status = "OPEN";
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
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getCategory() { return category; }
	public void setCategory(String category) { this.category = category; }
	public String getSeverity() { return severity; }
	public void setSeverity(String severity) { this.severity = severity; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public String getImpact() { return impact; }
	public void setImpact(String impact) { this.impact = impact; }
	public LocalDate getIncidentDate() { return incidentDate; }
	public void setIncidentDate(LocalDate incidentDate) { this.incidentDate = incidentDate; }
	public Instant getDetectedAt() { return detectedAt; }
	public void setDetectedAt(Instant detectedAt) { this.detectedAt = detectedAt; }
	public LocalDate getDueDate() { return dueDate; }
	public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
	public UUID getReportedBy() { return reportedBy; }
	public void setReportedBy(UUID reportedBy) { this.reportedBy = reportedBy; }
	public UUID getOwnerUserId() { return ownerUserId; }
	public void setOwnerUserId(UUID ownerUserId) { this.ownerUserId = ownerUserId; }
	public Instant getResolvedAt() { return resolvedAt; }
	public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
	public Instant getClosedAt() { return closedAt; }
	public void setClosedAt(Instant closedAt) { this.closedAt = closedAt; }
	public String getResolution() { return resolution; }
	public void setResolution(String resolution) { this.resolution = resolution; }
	public UUID getLinkedRiskId() { return linkedRiskId; }
	public void setLinkedRiskId(UUID linkedRiskId) { this.linkedRiskId = linkedRiskId; }
	public UUID getLinkedActivityId() { return linkedActivityId; }
	public void setLinkedActivityId(UUID linkedActivityId) { this.linkedActivityId = linkedActivityId; }
	public UUID getLinkedCorrectiveActionId() { return linkedCorrectiveActionId; }
	public void setLinkedCorrectiveActionId(UUID linkedCorrectiveActionId) { this.linkedCorrectiveActionId = linkedCorrectiveActionId; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
}
