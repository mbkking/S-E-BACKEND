// Entite JPA ProjectComponent du module M1 Projets et programmes.
package com.ong.se.project.domain;

import java.math.BigDecimal;
import java.time.Instant;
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
@Table(name = "project_components")
public class ProjectComponent {
	@Id
	private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private ProjectRef project;
	@Column(length = 50)
	private String code;
	@Column(nullable = false, length = 200)
	private String name;
	@Column(columnDefinition = "TEXT")
	private String description;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "axis_id")
	private ProjectAxis axis;
	@Column(nullable = false, precision = 19, scale = 2)
	private BigDecimal budget = BigDecimal.ZERO;
	@Column(name = "sort_order", nullable = false)
	private int sortOrder;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;
	@Version
	@Column(nullable = false)
	private long version;
	protected ProjectComponent() {}
	public ProjectComponent(ProjectRef project, String name) { this.project = project; this.name = name; }
	@PrePersist
	void prePersist() { if (id == null) id = UUID.randomUUID(); Instant now = Instant.now(); if (createdAt == null) createdAt = now; if (updatedAt == null) updatedAt = createdAt; }
	@PreUpdate
	void preUpdate() { updatedAt = Instant.now(); }
	public UUID getId() { return id; }
	public ProjectRef getProject() { return project; }
	public String getCode() { return code; }
	public void setCode(String code) { this.code = code; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public ProjectAxis getAxis() { return axis; }
	public void setAxis(ProjectAxis axis) { this.axis = axis; }
	public BigDecimal getBudget() { return budget; }
	public void setBudget(BigDecimal budget) { this.budget = budget; }
	public int getSortOrder() { return sortOrder; }
	public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
}
