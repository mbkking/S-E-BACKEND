// Entite JPA DocumentVersion du module M10.
package com.ong.se.document.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="document_versions")
public class DocumentVersion {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="document_id", nullable=false) private Document document;
 @Column(name="version_number", nullable=false) private int versionNumber;
 @Column(name="file_name", nullable=false, length=255) private String fileName;
 @Column(name="content_type", nullable=false, length=150) private String contentType;
 @Column(name="size_bytes", nullable=false) private long sizeBytes;
 @Column(length=64) private String sha256;
 @Column(name="storage_key", length=500) private String storageKey;
 @Column(name="upload_session_id", length=100) private String uploadSessionId;
 @Column(nullable=false) private boolean finalized = false;
 @Enumerated(EnumType.STRING) @Column(name="antivirus_status", nullable=false, length=30) private AntivirusStatus antivirusStatus = AntivirusStatus.PENDING;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected DocumentVersion() {}
 public DocumentVersion(Document document, int versionNumber, String fileName, String contentType, long sizeBytes){ this.document=document; this.versionNumber=versionNumber; this.fileName=fileName; this.contentType=contentType; this.sizeBytes=sizeBytes; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public Document getDocument(){return document;} public int getVersionNumber(){return versionNumber;} public String getFileName(){return fileName;}
 public String getContentType(){return contentType;} public long getSizeBytes(){return sizeBytes;} public String getSha256(){return sha256;} public void setSha256(String sha256){this.sha256=sha256;}
 public String getStorageKey(){return storageKey;} public void setStorageKey(String storageKey){this.storageKey=storageKey;} public String getUploadSessionId(){return uploadSessionId;} public void setUploadSessionId(String uploadSessionId){this.uploadSessionId=uploadSessionId;}
 public boolean isFinalized(){return finalized;} public void setFinalized(boolean finalized){this.finalized=finalized;} public AntivirusStatus getAntivirusStatus(){return antivirusStatus;} public void setAntivirusStatus(AntivirusStatus antivirusStatus){this.antivirusStatus=antivirusStatus;}
 public User getCreatedBy(){return createdBy;} public void setCreatedBy(User createdBy){this.createdBy=createdBy;} public Instant getCreatedAt(){return createdAt;}
}
