// Entite JPA AttachmentEntity du module M4.
package com.ong.se.collection.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="attachments")
public class AttachmentEntity {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="submission_id") private SubmissionEntity submission;
 @Column(name="client_uuid") private UUID clientUuid;
 @Column(length=255) private String filename;
 @Column(name="content_type", length=100) private String contentType;
 @Column(length=64) private String sha256;
 @Column(name="size_bytes") private Long sizeBytes;
 @Column(nullable=false, length=30) private String status = "PENDING";
 @Column(name="storage_key", length=512) private String storageKey;
 @Column(name="chunk_count", nullable=false) private int chunkCount;
 @Column(name="finalized_at") private Instant finalizedAt;
 @Column(name="expires_at") private Instant expiresAt;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected AttachmentEntity(){}
 public AttachmentEntity(UUID clientUuid){ this.clientUuid=clientUuid; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public SubmissionEntity getSubmission(){return submission;} public void setSubmission(SubmissionEntity submission){this.submission=submission;} public UUID getClientUuid(){return clientUuid;} public void setClientUuid(UUID clientUuid){this.clientUuid=clientUuid;}
 public String getFilename(){return filename;} public void setFilename(String filename){this.filename=filename;} public String getContentType(){return contentType;} public void setContentType(String contentType){this.contentType=contentType;}
 public String getSha256(){return sha256;} public void setSha256(String sha256){this.sha256=sha256;} public Long getSizeBytes(){return sizeBytes;} public void setSizeBytes(Long sizeBytes){this.sizeBytes=sizeBytes;}
 public String getStatus(){return status;} public void setStatus(String status){this.status=status;} public String getStorageKey(){return storageKey;} public void setStorageKey(String storageKey){this.storageKey=storageKey;}
 public int getChunkCount(){return chunkCount;} public void setChunkCount(int chunkCount){this.chunkCount=chunkCount;} public Instant getFinalizedAt(){return finalizedAt;} public void setFinalizedAt(Instant finalizedAt){this.finalizedAt=finalizedAt;}
 public Instant getExpiresAt(){return expiresAt;} public void setExpiresAt(Instant expiresAt){this.expiresAt=expiresAt;}
 public User getCreatedBy(){return createdBy;} public void setCreatedBy(User createdBy){this.createdBy=createdBy;} public Instant getCreatedAt(){return createdAt;}
}
