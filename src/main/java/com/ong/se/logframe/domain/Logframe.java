// Entite JPA Logframe du module M2.
package com.ong.se.logframe.domain;

import java.time.Instant;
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

@Entity
@Table(name = "logframes")
public class Logframe {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private ProjectRef project;

	@Column(name = "version_number", nullable = false)
	private int versionNumber = 1;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private LogframeStatus status = LogframeStatus.DRAFT;

	@Column(length = 255)
	private String title;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(name = "problem_statement", columnDefinition = "TEXT")
	private String problemStatement;

	@Column(columnDefinition = "TEXT")
	private String causes;

	@Column(name = "expected_changes", columnDefinition = "TEXT")
	private String expectedChanges;

	@Column(name = "result_chain", columnDefinition = "TEXT")
	private String resultChain;

	@Column(name = "external_conditions", columnDefinition = "TEXT")
	private String externalConditions;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "created_by")
	private User createdBy;

	@Column(name = "submitted_at")
	private Instant submittedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "submitted_by")
	private User submittedBy;

	@Column(name = "validated_at")
	private Instant validatedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "validated_by")
	private User validatedBy;

	@Column(name = "published_at")
	private Instant publishedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "published_by")
	private User publishedBy;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "source_logframe_id")
	private Logframe sourceLogframe;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	protected Logframe() {
	}

	public Logframe(ProjectRef project, int versionNumber) {
		this.project = project;
		this.versionNumber = versionNumber;
	}

	@PrePersist
	void prePersist() {
		if (id == null) id = UUID.randomUUID();
		Instant now = Instant.now();
		if (createdAt == null) createdAt = now;
		if (updatedAt == null) updatedAt = createdAt;
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public ProjectRef getProject() { return project; }
	public int getVersionNumber() { return versionNumber; }
	public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }
	public LogframeStatus getStatus() { return status; }
	public void setStatus(LogframeStatus status) { this.status = status; }
	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getProblemStatement() { return problemStatement; }
	public void setProblemStatement(String problemStatement) { this.problemStatement = problemStatement; }
	public String getCauses() { return causes; }
	public void setCauses(String causes) { this.causes = causes; }
	public String getExpectedChanges() { return expectedChanges; }
	public void setExpectedChanges(String expectedChanges) { this.expectedChanges = expectedChanges; }
	public String getResultChain() { return resultChain; }
	public void setResultChain(String resultChain) { this.resultChain = resultChain; }
	public String getExternalConditions() { return externalConditions; }
	public void setExternalConditions(String externalConditions) { this.externalConditions = externalConditions; }
	public User getCreatedBy() { return createdBy; }
	public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
	public Instant getSubmittedAt() { return submittedAt; }
	public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
	public User getSubmittedBy() { return submittedBy; }
	public void setSubmittedBy(User submittedBy) { this.submittedBy = submittedBy; }
	public Instant getValidatedAt() { return validatedAt; }
	public void setValidatedAt(Instant validatedAt) { this.validatedAt = validatedAt; }
	public User getValidatedBy() { return validatedBy; }
	public void setValidatedBy(User validatedBy) { this.validatedBy = validatedBy; }
	public Instant getPublishedAt() { return publishedAt; }
	public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }
	public User getPublishedBy() { return publishedBy; }
	public void setPublishedBy(User publishedBy) { this.publishedBy = publishedBy; }
	public Logframe getSourceLogframe() { return sourceLogframe; }
	public void setSourceLogframe(Logframe sourceLogframe) { this.sourceLogframe = sourceLogframe; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
}
