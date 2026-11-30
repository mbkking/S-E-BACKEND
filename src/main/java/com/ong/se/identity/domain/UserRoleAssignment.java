package com.ong.se.identity.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.organization.domain.Organization;
import com.ong.se.project.domain.ProjectRef;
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
import jakarta.persistence.Version;

/**
 * Affectation contextualisee : organisation obligatoire, projet optionnel et au
 * plus un niveau geographique. L'invariant est porte par la contrainte SQL.
 */
@Entity
@Table(name = "user_role_assignments")
public class UserRoleAssignment {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "role_id", nullable = false)
	private Role role;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "organization_id", nullable = false)
	private Organization organization;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "project_id")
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

	@Column(name = "assigned_by")
	private UUID assignedBy;

	@Column(name = "assigned_at", nullable = false)
	private Instant assignedAt;

	@Version
	@Column(nullable = false)
	private long version;

	protected UserRoleAssignment() {
	}

	public UserRoleAssignment(User user, Role role, Organization organization, ProjectRef project,
			Region region, Department department, Commune commune, Village village, UUID assignedBy) {
		this.user = user;
		this.role = role;
		this.organization = organization;
		this.project = project;
		this.region = region;
		this.department = department;
		this.commune = commune;
		this.village = village;
		this.assignedBy = assignedBy;
	}

	@PrePersist
	void prePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (assignedAt == null) {
			assignedAt = Instant.now();
		}
	}

	public UUID getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public Role getRole() {
		return role;
	}

	public Organization getOrganization() {
		return organization;
	}

	public ProjectRef getProject() {
		return project;
	}

	public Region getRegion() {
		return region;
	}

	public Department getDepartment() {
		return department;
	}

	public Commune getCommune() {
		return commune;
	}

	public Village getVillage() {
		return village;
	}

	public UUID getAssignedBy() {
		return assignedBy;
	}

	public Instant getAssignedAt() {
		return assignedAt;
	}

	public long getVersion() {
		return version;
	}
}
