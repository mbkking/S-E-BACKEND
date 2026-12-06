// Entite JPA RiskMitigationUpdate du module M9.
package com.ong.se.risk.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="risk_mitigation_updates")
public class RiskMitigationUpdate {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="mitigation_id", nullable=false) private RiskMitigation mitigation;
 @Column(name="progress_comment", columnDefinition="TEXT") private String progressComment;
 @Column(name="evidence_document_id") private UUID evidenceDocumentId;
 @Column(name="progress") private Integer progress;
 @Enumerated(EnumType.STRING) @Column(length=30) private MitigationStatus status;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected RiskMitigationUpdate() {}
 public RiskMitigationUpdate(RiskMitigation mitigation){ this.mitigation=mitigation; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public RiskMitigation getMitigation(){return mitigation;} public String getProgressComment(){return progressComment;} public void setProgressComment(String progressComment){this.progressComment=progressComment;}
 public UUID getEvidenceDocumentId(){return evidenceDocumentId;} public void setEvidenceDocumentId(UUID evidenceDocumentId){this.evidenceDocumentId=evidenceDocumentId;}
 public Integer getProgress(){return progress;} public void setProgress(Integer progress){this.progress=progress;}
 public MitigationStatus getStatus(){return status;} public void setStatus(MitigationStatus status){this.status=status;} public User getCreatedBy(){return createdBy;} public void setCreatedBy(User createdBy){this.createdBy=createdBy;}
 public Instant getCreatedAt(){return createdAt;}
}
