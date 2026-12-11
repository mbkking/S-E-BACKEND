package com.ong.se.transversal.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "notifications")
public class Notification {

	@Id
	private UUID id;

	@Column(name = "organization_id", nullable = false)
	private UUID organizationId;

	@Column(name = "recipient_user_id", nullable = false)
	private UUID recipientUserId;

	@Column(nullable = false, length = 60)
	private String type;

	@Column(nullable = false, length = 255)
	private String title;

	@Column(columnDefinition = "TEXT")
	private String body;

	@Column(name = "resource_type", length = 60)
	private String resourceType;

	@Column(name = "resource_id")
	private UUID resourceId;

	@Column(name = "read_at")
	private Instant readAt;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Notification() {
	}

	public Notification(UUID organizationId, UUID recipientUserId, String type, String title, String body,
			String resourceType, UUID resourceId) {
		this.organizationId = organizationId;
		this.recipientUserId = recipientUserId;
		this.type = type;
		this.title = title;
		this.body = body;
		this.resourceType = resourceType;
		this.resourceId = resourceId;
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
	public UUID getOrganizationId() { return organizationId; }
	public UUID getRecipientUserId() { return recipientUserId; }
	public String getType() { return type; }
	public String getTitle() { return title; }
	public String getBody() { return body; }
	public String getResourceType() { return resourceType; }
	public UUID getResourceId() { return resourceId; }
	public Instant getReadAt() { return readAt; }
	public void setReadAt(Instant readAt) { this.readAt = readAt; }
	public Instant getCreatedAt() { return createdAt; }
}
