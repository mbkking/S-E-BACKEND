// Entite JPA Document du module M10.
package com.ong.se.document.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User; import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name="documents")
public class Document {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="project_id") private ProjectRef project;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="organization_id") private com.ong.se.organization.domain.Organization organization;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="owner_id") private User owner;
 @Column(nullable=false, length=255) private String title;
 @Column(length=100) private String category;
 @Column(columnDefinition="TEXT") private String description;
 @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.JSON) @Column(columnDefinition="jsonb", nullable=false) private String tags = "[]";
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private DocumentConfidentiality confidentiality = DocumentConfidentiality.PROJECT;
 @Enumerated(EnumType.STRING) @Column(name="antivirus_status", nullable=false, length=30) private AntivirusStatus antivirusStatus = AntivirusStatus.PENDING;
 @Column(name="storage_provider", nullable=false, length=30) private String storageProvider = "LOCAL";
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
 public com.ong.se.organization.domain.Organization getOrganization(){return organization;} public void setOrganization(com.ong.se.organization.domain.Organization organization){this.organization=organization;}
 public User getOwner(){return owner;} public void setOwner(User owner){this.owner=owner;} public String getTitle(){return title;} public void setTitle(String title){this.title=title;}
 public String getCategory(){return category;} public void setCategory(String category){this.category=category;}
 public String getDescription(){return description;} public void setDescription(String description){this.description=description;}
 public String getTags(){return tags;} public void setTags(String tags){this.tags=tags;}
 public DocumentConfidentiality getConfidentiality(){return confidentiality;} public void setConfidentiality(DocumentConfidentiality confidentiality){this.confidentiality=confidentiality;}
 public String getRelatedEntityType(){return relatedEntityType;} public void setRelatedEntityType(String relatedEntityType){this.relatedEntityType=relatedEntityType;} public UUID getRelatedEntityId(){return relatedEntityId;} public void setRelatedEntityId(UUID relatedEntityId){this.relatedEntityId=relatedEntityId;}
 public DocumentStatus getStatus(){return status;} public void setStatus(DocumentStatus status){this.status=status;} public DocumentVersion getCurrentVersion(){return currentVersion;} public void setCurrentVersion(DocumentVersion currentVersion){this.currentVersion=currentVersion;}
 public AntivirusStatus getAntivirusStatus(){return antivirusStatus;} public void setAntivirusStatus(AntivirusStatus antivirusStatus){this.antivirusStatus=antivirusStatus;}
 public String getStorageProvider(){return storageProvider;} public void setStorageProvider(String storageProvider){this.storageProvider=storageProvider;}
 public String getArchivedReason(){return archivedReason;} public void setArchivedReason(String archivedReason){this.archivedReason=archivedReason;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
