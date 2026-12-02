// Entite JPA ProjectObjective du module M1 Projets et programmes.
package com.ong.se.project.domain;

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
import jakarta.persistence.Version;

@Entity
@Table(name = "project_objectives")
public class ProjectObjective {
	@Id
	private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private ProjectRef project;
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ProjectObjectiveType type;
	@Column(nullable = false, columnDefinition = "TEXT")
	private String text;
	@Column(name = "sort_order", nullable = false)
	private int sortOrder;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
	@Version
	@Column(nullable = false)
	private long version;
	protected ProjectObjective() {}
	public ProjectObjective(ProjectRef project, ProjectObjectiveType type, String text) {
		this.project = project; this.type = type; this.text = text;
	}
	@PrePersist
	void prePersist() {
		if (id == null) id = UUID.randomUUID();
		Instant now = Instant.now();
		if (createdAt == null) createdAt = now;
		if (updatedAt == null) updatedAt = createdAt;
	}
	@PreUpdate
	void preUpdate() { updatedAt = Instant.now(); }
	public UUID getId() { return id; }
	public ProjectRef getProject() { return project; }
	public ProjectObjectiveType getType() { return type; }
	public void setType(ProjectObjectiveType type) { this.type = type; }
	public String getText() { return text; }
	public void setText(String text) { this.text = text; }
	public int getSortOrder() { return sortOrder; }
	public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
}
