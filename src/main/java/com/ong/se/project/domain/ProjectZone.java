// Entite JPA ProjectZone du module M1 Projets et programmes.
package com.ong.se.project.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.reference.domain.Commune;
import com.ong.se.reference.domain.Department;
import com.ong.se.reference.domain.Region;
import com.ong.se.reference.domain.Village;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "project_zones")
public class ProjectZone {
	@Id
	private UUID id;
	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "project_id", nullable = false)
	private ProjectRef project;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "region_id")
	private Region region;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "department_id")
	private Department department;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "commune_id")
	private Commune commune;
	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "village_id")
	private Village village;
	@Column(name = "created_at", nullable = false)
	private Instant createdAt;
	protected ProjectZone() {}
	public ProjectZone(ProjectRef project) { this.project = project; }
	@PrePersist
	void prePersist() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = Instant.now(); }
	public UUID getId() { return id; }
	public ProjectRef getProject() { return project; }
	public Region getRegion() { return region; }
	public void setRegion(Region region) { this.region = region; }
	public Department getDepartment() { return department; }
	public void setDepartment(Department department) { this.department = department; }
	public Commune getCommune() { return commune; }
	public void setCommune(Commune commune) { this.commune = commune; }
	public Village getVillage() { return village; }
	public void setVillage(Village village) { this.village = village; }
	public Instant getCreatedAt() { return createdAt; }
}
