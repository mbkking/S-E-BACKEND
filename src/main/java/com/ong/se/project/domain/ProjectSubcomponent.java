// Entite JPA ProjectSubcomponent du module M1 Projets et programmes.
package com.ong.se.project.domain;
import java.math.BigDecimal; import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name = "project_subcomponents")
public class ProjectSubcomponent {
 @Id private UUID id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "component_id", nullable = false) private ProjectComponent component;
 @Column(length = 50) private String code;
 @Column(nullable = false, length = 200) private String name;
 @Column(columnDefinition = "TEXT") private String description;
 @Column(nullable = false, precision = 19, scale = 2) private BigDecimal budget = BigDecimal.ZERO;
 @Column(name = "sort_order", nullable = false) private int sortOrder;
 @Column(name = "created_at", nullable = false) private Instant createdAt;
 @Column(name = "updated_at", nullable = false) private Instant updatedAt;
 @Version @Column(nullable = false) private long version;
 protected ProjectSubcomponent() {}
 /** B52 : deplacement vers une autre composante du meme projet (controle par le service). */
 public void setComponent(ProjectComponent component) { this.component = component; }
 public ProjectSubcomponent(ProjectComponent component, String name) { this.component = component; this.name = name; }
 @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); Instant now = Instant.now(); if (createdAt == null) createdAt = now; if (updatedAt == null) updatedAt = createdAt; }
 @PreUpdate void preUpdate() { updatedAt = Instant.now(); }
 public UUID getId() { return id; } public ProjectComponent getComponent() { return component; }
 public String getCode() { return code; } public void setCode(String code) { this.code = code; }
 public String getName() { return name; } public void setName(String name) { this.name = name; }
 public String getDescription() { return description; } public void setDescription(String description) { this.description = description; }
 public BigDecimal getBudget() { return budget; } public void setBudget(BigDecimal budget) { this.budget = budget; }
 public int getSortOrder() { return sortOrder; } public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
 public Instant getCreatedAt() { return createdAt; } public Instant getUpdatedAt() { return updatedAt; } public long getVersion() { return version; }
}
