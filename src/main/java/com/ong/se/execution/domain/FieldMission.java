// Entite JPA FieldMission (A1.5).
package com.ong.se.execution.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User; import com.ong.se.project.domain.ProjectRef; import com.ong.se.project.domain.ProjectZone;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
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
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "zone_id") private ProjectZone zone;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "responsible_user_id") private User responsible;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name = "team_user_ids", columnDefinition = "jsonb") private String teamUserIds;
 @Column(columnDefinition = "TEXT") private String program;
 @Column(columnDefinition = "TEXT") private String findings;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name = "evidence_document_ids", columnDefinition = "jsonb") private String evidenceDocumentIds;
 @Column(name = "actual_start") private Instant actualStart;
 @Column(name = "actual_end") private Instant actualEnd;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "validated_by") private User validatedBy;
 @Column(name = "validated_at") private Instant validatedAt;
 @Column(name = "validation_comment", columnDefinition = "TEXT") private String validationComment;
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
 public ProjectZone getZone() { return zone; } public void setZone(ProjectZone zone) { this.zone = zone; }
 public User getResponsible() { return responsible; } public void setResponsible(User responsible) { this.responsible = responsible; }
 public String getTeamUserIds() { return teamUserIds; } public void setTeamUserIds(String teamUserIds) { this.teamUserIds = teamUserIds; }
 public String getProgram() { return program; } public void setProgram(String program) { this.program = program; }
 public String getFindings() { return findings; } public void setFindings(String findings) { this.findings = findings; }
 public String getEvidenceDocumentIds() { return evidenceDocumentIds; } public void setEvidenceDocumentIds(String evidenceDocumentIds) { this.evidenceDocumentIds = evidenceDocumentIds; }
 public Instant getActualStart() { return actualStart; } public void setActualStart(Instant actualStart) { this.actualStart = actualStart; }
 public Instant getActualEnd() { return actualEnd; } public void setActualEnd(Instant actualEnd) { this.actualEnd = actualEnd; }
 public User getValidatedBy() { return validatedBy; } public void setValidatedBy(User validatedBy) { this.validatedBy = validatedBy; }
 public Instant getValidatedAt() { return validatedAt; } public void setValidatedAt(Instant validatedAt) { this.validatedAt = validatedAt; }
 public String getValidationComment() { return validationComment; } public void setValidationComment(String validationComment) { this.validationComment = validationComment; }
 public User getCreatedBy() { return createdBy; } public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
 public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
}
