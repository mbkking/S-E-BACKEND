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

	@Column(nullable = false, length = 30)
	private String severity = "MEDIUM";

	@Column(nullable = false, length = 30)
	private String status = "OPEN";

	@Column(name = "incident_date")
	private LocalDate incidentDate;

	@Column(name = "reported_by")
	private UUID reportedBy;

	@Column(name = "resolved_at")
	private Instant resolvedAt;

	@Column(columnDefinition = "TEXT")
	private String resolution;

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
	public String getSeverity() { return severity; }
	public void setSeverity(String severity) { this.severity = severity; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public LocalDate getIncidentDate() { return incidentDate; }
	public void setIncidentDate(LocalDate incidentDate) { this.incidentDate = incidentDate; }
	public UUID getReportedBy() { return reportedBy; }
	public void setReportedBy(UUID reportedBy) { this.reportedBy = reportedBy; }
	public Instant getResolvedAt() { return resolvedAt; }
	public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
	public String getResolution() { return resolution; }
	public void setResolution(String resolution) { this.resolution = resolution; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
}
