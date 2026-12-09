// Entite JPA ProjectSector du module M1 Projets et programmes (B26).
package com.ong.se.project.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

/** Liaison entre un projet et un secteur d'intervention. */
@Entity
@Table(name = "project_sectors")
public class ProjectSector {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private ProjectRef project;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "sector_id", nullable = false)
	private Sector sector;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected ProjectSector() {
	}

	public ProjectSector(ProjectRef project, Sector sector) {
		this.project = project;
		this.sector = sector;
	}

	@PrePersist
	void prePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (createdAt == null) {
			createdAt = Instant.now();
		}
	}

	public UUID getId() { return id; }
	public ProjectRef getProject() { return project; }
	public Sector getSector() { return sector; }
	public Instant getCreatedAt() { return createdAt; }
}
