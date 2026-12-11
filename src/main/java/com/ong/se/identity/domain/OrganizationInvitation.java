package com.ong.se.identity.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.organization.domain.Organization;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "organization_invitations")
public class OrganizationInvitation {
	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "organization_id", nullable = false)
	private Organization organization;

	@Column(nullable = false, length = 320)
	private String email;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "role_id")
	private Role role;

	@Column(name = "token_hash", nullable = false, unique = true, length = 128)
	private String tokenHash;

	@Column(nullable = false, length = 30)
	private String status = "PENDING";

	@Column(name = "expires_at", nullable = false)
	private Instant expiresAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "invited_by_user_id")
	private User invitedBy;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "accepted_by_user_id")
	private User acceptedBy;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "accepted_at")
	private Instant acceptedAt;

	@Column(name = "revoked_at")
	private Instant revokedAt;

	@Column(columnDefinition = "TEXT")
	private String note;

	protected OrganizationInvitation() {}

	public OrganizationInvitation(Organization organization, String email, Role role, String tokenHash, Instant expiresAt, User invitedBy) {
		this.organization = organization;
		this.email = email;
		this.role = role;
		this.tokenHash = tokenHash;
		this.expiresAt = expiresAt;
		this.invitedBy = invitedBy;
	}

	@PrePersist
	void prePersist() {
		if (id == null) id = UUID.randomUUID();
		if (createdAt == null) createdAt = Instant.now();
		if (status == null) status = "PENDING";
	}

	public UUID getId() { return id; }
	public Organization getOrganization() { return organization; }
	public String getEmail() { return email; }
	public Role getRole() { return role; }
	public String getTokenHash() { return tokenHash; }
	public String getStatus() { return status; }
	public void setStatus(String status) { this.status = status; }
	public Instant getExpiresAt() { return expiresAt; }
	public User getInvitedBy() { return invitedBy; }
	public User getAcceptedBy() { return acceptedBy; }
	public void setAcceptedBy(User acceptedBy) { this.acceptedBy = acceptedBy; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getAcceptedAt() { return acceptedAt; }
	public void setAcceptedAt(Instant acceptedAt) { this.acceptedAt = acceptedAt; }
	public Instant getRevokedAt() { return revokedAt; }
	public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
	public String getNote() { return note; }
	public void setNote(String note) { this.note = note; }
}
