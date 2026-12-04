// Entite JPA FieldMission (A1.5).
package com.ong.se.execution.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User; import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name = "field_missions")
public class FieldMission {
 @Id private UUID id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "project_id", nullable = false) private ProjectRef project;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "agent_user_id") private User agent;
 @Column(nullable = false, length = 255) private String title;
 @Column(columnDefinition = "TEXT") private String objective;
 @Column(length = 255) private String location;
 @Column(name = "planned_start") private Instant plannedStart;
 @Column(name = "planned_end") private Instant plannedEnd;
 @Column(nullable = false, length = 30) private String status = "PLANNED";
 @Column(columnDefinition = "TEXT") private String report;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "created_by") private User createdBy;
 @Column(name = "created_at", nullable = false) private Instant createdAt;
 @Column(name = "updated_at", nullable = false) private Instant updatedAt;
 protected FieldMission() {}
 public FieldMission(ProjectRef project, String title) { this.project = project; this.title = title; }
 @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); Instant now = Instant.now(); if (createdAt == null) createdAt = now; if (updatedAt == null) updatedAt = createdAt; }
 @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
 public UUID getId() { return id; } public ProjectRef getProject() { return project; }
 public User getAgent() { return agent; } public void setAgent(User agent) { this.agent = agent; }
 public String getTitle() { return title; } public void setTitle(String title) { this.title = title; }
 public String getObjective() { return objective; } public void setObjective(String objective) { this.objective = objective; }
 public String getLocation() { return location; } public void setLocation(String location) { this.location = location; }
 public Instant getPlannedStart() { return plannedStart; } public void setPlannedStart(Instant plannedStart) { this.plannedStart = plannedStart; }
 public Instant getPlannedEnd() { return plannedEnd; } public void setPlannedEnd(Instant plannedEnd) { this.plannedEnd = plannedEnd; }
 public String getStatus() { return status; } public void setStatus(String status) { this.status = status; }
 public String getReport() { return report; } public void setReport(String report) { this.report = report; }
 public User getCreatedBy() { return createdBy; } public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
 public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
}
