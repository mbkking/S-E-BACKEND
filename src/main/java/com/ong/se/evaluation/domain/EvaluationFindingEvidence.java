// Entite JPA EvaluationFindingEvidence du module M7.
package com.ong.se.evaluation.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="evaluation_finding_evidence")
public class EvaluationFindingEvidence {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="finding_id", nullable=false) private EvaluationFinding finding;
 @Column(name="document_id", nullable=false) private UUID documentId;
 @Column(columnDefinition="TEXT") private String note;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected EvaluationFindingEvidence() {}
 public EvaluationFindingEvidence(EvaluationFinding finding, UUID documentId){ this.finding=finding; this.documentId=documentId; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public EvaluationFinding getFinding(){return finding;} public UUID getDocumentId(){return documentId;}
 public String getNote(){return note;} public void setNote(String note){this.note=note;} public Instant getCreatedAt(){return createdAt;}
}
