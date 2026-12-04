// Entite JPA FormEntity du module M4.
package com.ong.se.collection.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.project.domain.ProjectRef; import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="forms")
public class FormEntity {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="project_id", nullable=false) private ProjectRef project;
 @Column(nullable=false, length=80) private String code;
 @Column(nullable=false, length=255) private String title;
 @Column(columnDefinition="TEXT") private String description;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private FormStatus status = FormStatus.DRAFT;
 @Column(name="draft_schema_json", columnDefinition="TEXT") private String draftSchemaJson;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="published_version_id") private FormVersionEntity publishedVersion;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 @Column(name="expires_at") private Instant expiresAt;
 @Column(name="lifecycle_reason", columnDefinition="TEXT") private String lifecycleReason;
 @Version @Column(nullable=false) private long version;
 protected FormEntity(){}
 public FormEntity(ProjectRef project, String code, String title){ this.project=project; this.code=code; this.title=title; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public ProjectRef getProject(){return project;} public String getCode(){return code;} public void setCode(String code){this.code=code;}
 public String getTitle(){return title;} public void setTitle(String title){this.title=title;} public String getDescription(){return description;} public void setDescription(String description){this.description=description;}
 public FormStatus getStatus(){return status;} public void setStatus(FormStatus status){this.status=status;} public String getDraftSchemaJson(){return draftSchemaJson;} public void setDraftSchemaJson(String draftSchemaJson){this.draftSchemaJson=draftSchemaJson;}
 public FormVersionEntity getPublishedVersion(){return publishedVersion;} public void setPublishedVersion(FormVersionEntity publishedVersion){this.publishedVersion=publishedVersion;}
 public User getCreatedBy(){return createdBy;} public void setCreatedBy(User createdBy){this.createdBy=createdBy;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;} public Instant getExpiresAt(){return expiresAt;} public void setExpiresAt(Instant expiresAt){this.expiresAt=expiresAt;} public String getLifecycleReason(){return lifecycleReason;} public void setLifecycleReason(String lifecycleReason){this.lifecycleReason=lifecycleReason;} public long getVersion(){return version;}
}
