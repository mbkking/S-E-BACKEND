// Entite JPA Partner du module M1 Projets et programmes.
//
// Les bailleurs financiers sont geres par Donor. Partner represente les
// partenaires de mise en oeuvre, institutionnels et autres parties prenantes.
package com.ong.se.project.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.organization.domain.Organization;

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
@Table(name = "partners")
public class Partner {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "organization_id")
	private Organization organization;

	@Column(length = 50)
	private String code;

	@Column(nullable = false, length = 200)
	private String name;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private PartnerType type = PartnerType.OTHER;

	@Column(length = 100)
	private String country;

	@Column(columnDefinition = "TEXT")
	private String address;

	@Column(name = "contact_name", length = 200)
	private String contactName;

	@Column(name = "contact_email", length = 200)
	private String contactEmail;

	@Column(name = "contact_phone", length = 50)
	private String contactPhone;

	@Column(length = 320)
	private String website;

	@Column(columnDefinition = "TEXT")
	private String notes;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "archived_at")
	private Instant archivedAt;

	@Column(name = "archive_reason", columnDefinition = "TEXT")
	private String archiveReason;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(nullable = false)
	private long version;

	protected Partner() {
	}

	public Partner(Organization organization, String code, String name, PartnerType type) {
		this.organization = organization;
		this.code = code;
		this.name = name;
		this.type = type == null ? PartnerType.OTHER : type;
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
		if (type == null) {
			type = PartnerType.OTHER;
		}
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public Organization getOrganization() { return organization; }
	public void setOrganization(Organization organization) { this.organization = organization; }
	public String getCode() { return code; }
	public void setCode(String code) { this.code = code; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public PartnerType getType() { return type; }
	public void setType(PartnerType type) { this.type = type; }
	public String getCountry() { return country; }
	public void setCountry(String country) { this.country = country; }
	public String getAddress() { return address; }
	public void setAddress(String address) { this.address = address; }
	public String getContactName() { return contactName; }
	public void setContactName(String contactName) { this.contactName = contactName; }
	public String getContactEmail() { return contactEmail; }
	public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }
	public String getContactPhone() { return contactPhone; }
	public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }
	public String getWebsite() { return website; }
	public void setWebsite(String website) { this.website = website; }
	public String getNotes() { return notes; }
	public void setNotes(String notes) { this.notes = notes; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
	public Instant getArchivedAt() { return archivedAt; }
	public void setArchivedAt(Instant archivedAt) { this.archivedAt = archivedAt; }
	public String getArchiveReason() { return archiveReason; }
	public void setArchiveReason(String archiveReason) { this.archiveReason = archiveReason; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
}
