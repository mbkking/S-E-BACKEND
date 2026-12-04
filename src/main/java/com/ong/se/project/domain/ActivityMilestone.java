// Entite JPA ActivityMilestone (A2.3).
package com.ong.se.project.domain;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
@Entity @Table(name = "activity_milestones")
public class ActivityMilestone {
 @Id private UUID id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "activity_id", nullable = false) private ProjectActivity activity;
 @Column(nullable = false, length = 255) private String title;
 @Column(name = "planned_date") private LocalDate plannedDate;
 @Column(precision = 10, scale = 2) private BigDecimal weight;
 @Column(columnDefinition = "TEXT") private String deliverable;
 @Column(name = "completed_at") private Instant completedAt;
 @Column(name = "completed_comment", columnDefinition = "TEXT") private String completedComment;
 @JdbcTypeCode(SqlTypes.JSON)
 @Column(name = "evidence_document_ids", columnDefinition = "jsonb", nullable = false) private String evidenceDocumentIds = "[]";
 @Column(nullable = false) private boolean active = true;
 @Column(name = "created_at", nullable = false) private Instant createdAt;
 @Column(name = "updated_at", nullable = false) private Instant updatedAt;
 protected ActivityMilestone() {}
 public ActivityMilestone(ProjectActivity activity, String title) { this.activity = activity; this.title = title; }
 @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); Instant now = Instant.now(); if (createdAt == null) createdAt = now; if (updatedAt == null) updatedAt = createdAt; if (evidenceDocumentIds == null) evidenceDocumentIds = "[]"; }
 @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
 public UUID getId() { return id; } public ProjectActivity getActivity() { return activity; }
 public String getTitle() { return title; } public void setTitle(String title) { this.title = title; }
 public LocalDate getPlannedDate() { return plannedDate; } public void setPlannedDate(LocalDate plannedDate) { this.plannedDate = plannedDate; }
 public BigDecimal getWeight() { return weight; } public void setWeight(BigDecimal weight) { this.weight = weight; }
 public String getDeliverable() { return deliverable; } public void setDeliverable(String deliverable) { this.deliverable = deliverable; }
 public Instant getCompletedAt() { return completedAt; } public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
 public String getCompletedComment() { return completedComment; } public void setCompletedComment(String completedComment) { this.completedComment = completedComment; }
 public String getEvidenceDocumentIds() { return evidenceDocumentIds; } public void setEvidenceDocumentIds(String evidenceDocumentIds) { this.evidenceDocumentIds = evidenceDocumentIds; }
 public boolean isActive() { return active; } public void setActive(boolean active) { this.active = active; }
 public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; }
}
