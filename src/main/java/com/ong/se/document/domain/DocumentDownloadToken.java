// Entite JPA DocumentDownloadToken du module M10.
package com.ong.se.document.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="document_download_tokens")
public class DocumentDownloadToken {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="document_id", nullable=false) private Document document;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="version_id", nullable=false) private DocumentVersion version;
 @Column(nullable=false, unique=true, length=120) private String token;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private DownloadTokenPurpose purpose;
 @Column(name="expires_at", nullable=false) private Instant expiresAt;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="used_at") private Instant usedAt;
 protected DocumentDownloadToken() {}
 public DocumentDownloadToken(Document document, DocumentVersion version, String token, DownloadTokenPurpose purpose, Instant expiresAt){ this.document=document; this.version=version; this.token=token; this.purpose=purpose; this.expiresAt=expiresAt; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public Document getDocument(){return document;} public DocumentVersion getVersion(){return version;} public String getToken(){return token;} public DownloadTokenPurpose getPurpose(){return purpose;}
 public Instant getExpiresAt(){return expiresAt;} public User getCreatedBy(){return createdBy;} public void setCreatedBy(User createdBy){this.createdBy=createdBy;} public Instant getCreatedAt(){return createdAt;} public Instant getUsedAt(){return usedAt;} public void setUsedAt(Instant usedAt){this.usedAt=usedAt;}
}
