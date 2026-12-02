// Entite JPA ProjectCalendarItem du module M1 Projets et programmes.
package com.ong.se.project.domain;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name = "project_calendar_items")
public class ProjectCalendarItem {
 @Id private UUID id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "project_id", nullable = false) private ProjectRef project;
 @Column(nullable = false, length = 200) private String label;
 @Column(columnDefinition = "TEXT") private String description;
 @Column(name = "start_date") private LocalDate startDate;
 @Column(name = "end_date") private LocalDate endDate;
 @Column(nullable = false) private boolean milestone = false;
 @Column(name = "sort_order", nullable = false) private int sortOrder;
 @Column(name = "created_at", nullable = false) private Instant createdAt;
 @Column(name = "updated_at", nullable = false) private Instant updatedAt;
 @Version @Column(nullable = false) private long version;
 protected ProjectCalendarItem() {}
 public ProjectCalendarItem(ProjectRef project, String label) { this.project = project; this.label = label; }
 @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); Instant now = Instant.now(); if (createdAt == null) createdAt = now; if (updatedAt == null) updatedAt = createdAt; }
 @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
 public UUID getId() { return id; } public ProjectRef getProject() { return project; }
 public String getLabel() { return label; } public void setLabel(String label) { this.label = label; }
 public String getDescription() { return description; } public void setDescription(String description) { this.description = description; }
 public LocalDate getStartDate() { return startDate; } public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
 public LocalDate getEndDate() { return endDate; } public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
 public boolean isMilestone() { return milestone; } public void setMilestone(boolean milestone) { this.milestone = milestone; }
 public int getSortOrder() { return sortOrder; } public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
 public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; } public long getVersion() { return version; }
}
