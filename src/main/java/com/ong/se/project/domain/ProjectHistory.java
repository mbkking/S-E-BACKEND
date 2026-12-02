// Entite JPA ProjectHistory du module M1 Projets et programmes.
package com.ong.se.project.domain;
import java.time.Instant; import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name = "project_history")
public class ProjectHistory {
 @Id private UUID id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "project_id", nullable = false) private ProjectRef project;
 @Column(nullable = false, length = 100) private String action;
 @Column(name = "status_from", length = 30) private String statusFrom;
 @Column(name = "status_to", length = 30) private String statusTo;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "actor_id") private User actor;
 @Column(columnDefinition = "TEXT") private String comment;
 @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb") private String payload;
 @Column(name = "occurred_at", nullable = false) private Instant occurredAt;
 protected ProjectHistory() {}
 public ProjectHistory(ProjectRef project, String action) { this.project = project; this.action = action; }
 @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (occurredAt == null) occurredAt = Instant.now(); }
 public UUID getId() { return id; } public ProjectRef getProject() { return project; }
 public String getAction() { return action; } public void setAction(String action) { this.action = action; }
 public String getStatusFrom() { return statusFrom; } public void setStatusFrom(String statusFrom) { this.statusFrom = statusFrom; }
 public String getStatusTo() { return statusTo; } public void setStatusTo(String statusTo) { this.statusTo = statusTo; }
 public User getActor() { return actor; } public void setActor(User actor) { this.actor = actor; }
 public String getComment() { return comment; } public void setComment(String comment) { this.comment = comment; }
 public String getPayload() { return payload; } public void setPayload(String payload) { this.payload = payload; }
 public Instant getOccurredAt() { return occurredAt; } public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
}
