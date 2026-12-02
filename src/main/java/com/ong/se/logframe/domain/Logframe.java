// Entite JPA Logframe du module M2.
package com.ong.se.logframe.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User; import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name = "logframes")
public class Logframe {
 @Id private UUID id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "project_id", nullable = false) private ProjectRef project;
 @Column(name = "version_number", nullable = false) private int versionNumber = 1;
 @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private LogframeStatus status = LogframeStatus.DRAFT;
 @Column(length = 255) private String title;
 @Column(columnDefinition = "TEXT") private String description;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "created_by") private User createdBy;
 @Column(name = "published_at") private Instant publishedAt;
 @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "published_by") private User publishedBy;
 @Column(name = "created_at", nullable = false) private Instant createdAt;
 @Column(name = "updated_at", nullable = false) private Instant updatedAt;
 protected Logframe() {}
 public Logframe(ProjectRef project, int versionNumber) { this.project = project; this.versionNumber = versionNumber; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){ return id; } public ProjectRef getProject(){ return project; } public int getVersionNumber(){ return versionNumber; } public void setVersionNumber(int v){ versionNumber=v; }
 public LogframeStatus getStatus(){ return status; } public void setStatus(LogframeStatus status){ this.status=status; }
 public String getTitle(){ return title; } public void setTitle(String title){ this.title=title; }
 public String getDescription(){ return description; } public void setDescription(String description){ this.description=description; }
 public User getCreatedBy(){ return createdBy; } public void setCreatedBy(User createdBy){ this.createdBy=createdBy; }
 public Instant getPublishedAt(){ return publishedAt; } public void setPublishedAt(Instant publishedAt){ this.publishedAt=publishedAt; }
 public User getPublishedBy(){ return publishedBy; } public void setPublishedBy(User publishedBy){ this.publishedBy=publishedBy; }
 public Instant getCreatedAt(){ return createdAt; } public Instant getUpdatedAt(){ return updatedAt; }
}
