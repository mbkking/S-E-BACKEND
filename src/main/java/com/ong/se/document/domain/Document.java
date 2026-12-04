// Entite JPA Document du module M10.
package com.ong.se.document.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User; import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name="documents")
public class Document {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="project_id") private ProjectRef project;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="owner_id") private User owner;
 @Column(nullable=false, length=255) private String title;
 @Column(length=100) private String category;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private DocumentConfidentiality confidentiality = DocumentConfidentiality.PROJECT;
 @Column(name="related_entity_type", length=100) private String relatedEntityType;
 @Column(name="related_entity_id") private UUID relatedEntityId;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private DocumentStatus status = DocumentStatus.DRAFT;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="current_version_id") private DocumentVersion currentVersion;
 @Column(name="archived_reason", columnDefinition="TEXT") private String archivedReason;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected Document() {}
 public Document(String title){ this.title=title; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public ProjectRef getProject(){return project;} public void setProject(ProjectRef project){this.project=project;}
 public User getOwner(){return owner;} public void setOwner(User owner){this.owner=owner;} public String getTitle(){return title;} public void setTitle(String title){this.title=title;}
 public String getCategory(){return category;} public void setCategory(String category){this.category=category;} public DocumentConfidentiality getConfidentiality(){return confidentiality;} public void setConfidentiality(DocumentConfidentiality confidentiality){this.confidentiality=confidentiality;}
 public String getRelatedEntityType(){return relatedEntityType;} public void setRelatedEntityType(String relatedEntityType){this.relatedEntityType=relatedEntityType;} public UUID getRelatedEntityId(){return relatedEntityId;} public void setRelatedEntityId(UUID relatedEntityId){this.relatedEntityId=relatedEntityId;}
 public DocumentStatus getStatus(){return status;} public void setStatus(DocumentStatus status){this.status=status;} public DocumentVersion getCurrentVersion(){return currentVersion;} public void setCurrentVersion(DocumentVersion currentVersion){this.currentVersion=currentVersion;}
 public String getArchivedReason(){return archivedReason;} public void setArchivedReason(String archivedReason){this.archivedReason=archivedReason;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
