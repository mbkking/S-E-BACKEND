// Entite JPA ProjectActivity du module M1 Projets et programmes.
package com.ong.se.project.domain;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
@Entity @Table(name = "project_activities")
public class ProjectActivity {
 @Id private UUID id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "project_id", nullable = false) private ProjectRef project;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "subcomponent_id", nullable = false) private ProjectSubcomponent subcomponent;
 @Column(length = 50) private String code;
 @Column(nullable = false, length = 200) private String name;
 @Column(columnDefinition = "TEXT") private String description;
 @Column(nullable = false, length = 30) private String status = "PLANIFIEE";
 @Column(name = "start_date") private LocalDate startDate;
 @Column(name = "end_date") private LocalDate endDate;
 @Column(precision = 19, scale = 2) private BigDecimal quantity;
 @Column(length = 50) private String unit;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "responsible_user_id") private User responsible;
 @Column(precision = 10, scale = 2) private BigDecimal weight;
 @Column(name = "planned_budget_amount", precision = 19, scale = 2) private BigDecimal plannedBudgetAmount;
 @Column(name = "planned_budget_currency", length = 3) private String plannedBudgetCurrency;
 @Column(name = "completed_at") private Instant completedAt;
 @Column(name = "cancelled_reason", columnDefinition = "TEXT") private String cancelledReason;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "zone_id") private ProjectZone zone;
 @Column(name = "actual_start_date") private LocalDate actualStartDate;
 @Column(name = "actual_end_date") private LocalDate actualEndDate;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name = "evidence_document_ids", columnDefinition = "jsonb") private String evidenceDocumentIds;
 @Column(nullable = false) private boolean blocked = false;
 @Column(name = "blocked_reason", columnDefinition = "TEXT") private String blockedReason;
 @Column(name = "created_at", nullable = false) private Instant createdAt;
 @Column(name = "updated_at", nullable = false) private Instant updatedAt;
 @Version @Column(nullable = false) private long version;
 protected ProjectActivity() {}
 public ProjectActivity(ProjectRef project, ProjectSubcomponent subcomponent, String name) { this.project = project; this.subcomponent = subcomponent; this.name = name; }
 @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); Instant now = Instant.now(); if (createdAt == null) createdAt = now; if (updatedAt == null) updatedAt = createdAt; }
 @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
 public UUID getId() { return id; } public ProjectRef getProject() { return project; } public ProjectSubcomponent getSubcomponent() { return subcomponent; }
 public String getCode() { return code; } public void setCode(String code) { this.code = code; }
 public String getName() { return name; } public void setName(String name) { this.name = name; }
 public String getDescription() { return description; } public void setDescription(String description) { this.description = description; }
 public String getStatus() { return status; } public void setStatus(String status) { this.status = status; }
 public LocalDate getStartDate() { return startDate; } public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
 public LocalDate getEndDate() { return endDate; } public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
 public BigDecimal getQuantity() { return quantity; } public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
 public String getUnit() { return unit; } public void setUnit(String unit) { this.unit = unit; }
 public User getResponsible() { return responsible; } public void setResponsible(User responsible) { this.responsible = responsible; }
 public BigDecimal getWeight() { return weight; } public void setWeight(BigDecimal weight) { this.weight = weight; }
 public BigDecimal getPlannedBudgetAmount() { return plannedBudgetAmount; } public void setPlannedBudgetAmount(BigDecimal plannedBudgetAmount) { this.plannedBudgetAmount = plannedBudgetAmount; }
 public String getPlannedBudgetCurrency() { return plannedBudgetCurrency; } public void setPlannedBudgetCurrency(String plannedBudgetCurrency) { this.plannedBudgetCurrency = plannedBudgetCurrency; }
 public Instant getCompletedAt() { return completedAt; } public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
 public String getCancelledReason() { return cancelledReason; } public void setCancelledReason(String cancelledReason) { this.cancelledReason = cancelledReason; }
 public ProjectZone getZone() { return zone; } public void setZone(ProjectZone zone) { this.zone = zone; }
 public LocalDate getActualStartDate() { return actualStartDate; } public void setActualStartDate(LocalDate actualStartDate) { this.actualStartDate = actualStartDate; }
 public LocalDate getActualEndDate() { return actualEndDate; } public void setActualEndDate(LocalDate actualEndDate) { this.actualEndDate = actualEndDate; }
 public String getEvidenceDocumentIds() { return evidenceDocumentIds; } public void setEvidenceDocumentIds(String evidenceDocumentIds) { this.evidenceDocumentIds = evidenceDocumentIds; }
 public boolean isBlocked() { return blocked; } public void setBlocked(boolean blocked) { this.blocked = blocked; }
 public String getBlockedReason() { return blockedReason; } public void setBlockedReason(String blockedReason) { this.blockedReason = blockedReason; }
 public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; } public long getVersion() { return version; }
}
