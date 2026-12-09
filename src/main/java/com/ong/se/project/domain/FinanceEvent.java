// Entite JPA FinanceEvent du module M1 Projets et programmes (chaine financiere lot 5A).
package com.ong.se.project.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "finance_events")
public class FinanceEvent {
	@Id
	private UUID id;
	@Column(name = "project_id", nullable = false)
	private UUID projectId;
	@Column(length = 30, nullable = false)
	private String entityType;
	@Column(name = "entity_id", nullable = false)
	private UUID entityId;
	@Column(length = 60, nullable = false)
	private String action;
	@Column(columnDefinition = "TEXT")
	private String reason;
	@Column(name = "actor_id")
	private UUID actorId;
	@Column(name = "actor_name", length = 200, nullable = false)
	private String actorName;
	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@PrePersist
	void prePersist() {
		if (id == null) {
			id = UUID.randomUUID();
		}
		if (occurredAt == null) {
			occurredAt = Instant.now();
		}
	}

	protected FinanceEvent() {
	}

	public FinanceEvent(UUID projectId, String entityType, UUID entityId, String action, String reason, UUID actorId,
			String actorName, Instant occurredAt) {
		this.projectId = projectId;
		this.entityType = entityType;
		this.entityId = entityId;
		this.action = action;
		this.reason = reason;
		this.actorId = actorId;
		this.actorName = actorName;
		this.occurredAt = occurredAt;
	}

	public UUID getId() { return id; }
	public UUID getProjectId() { return projectId; }
	public void setProjectId(UUID projectId) { this.projectId = projectId; }
	public String getEntityType() { return entityType; }
	public void setEntityType(String entityType) { this.entityType = entityType; }
	public UUID getEntityId() { return entityId; }
	public void setEntityId(UUID entityId) { this.entityId = entityId; }
	public String getAction() { return action; }
	public void setAction(String action) { this.action = action; }
	public String getReason() { return reason; }
	public void setReason(String reason) { this.reason = reason; }
	public UUID getActorId() { return actorId; }
	public void setActorId(UUID actorId) { this.actorId = actorId; }
	public String getActorName() { return actorName; }
	public void setActorName(String actorName) { this.actorName = actorName; }
	public Instant getOccurredAt() { return occurredAt; }
	public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
}
