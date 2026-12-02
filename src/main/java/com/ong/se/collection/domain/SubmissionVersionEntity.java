// Entite JPA SubmissionVersionEntity du module M4.
package com.ong.se.collection.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="submission_versions")
public class SubmissionVersionEntity {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="submission_id", nullable=false) private SubmissionEntity submission;
 @Column(name="version_number", nullable=false) private int versionNumber;
 @Column(name="payload_json", nullable=false, columnDefinition="TEXT") private String payloadJson;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 protected SubmissionVersionEntity(){}
 public SubmissionVersionEntity(SubmissionEntity submission, int versionNumber, String payloadJson, User createdBy){ this.submission=submission; this.versionNumber=versionNumber; this.payloadJson=payloadJson; this.createdBy=createdBy; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public SubmissionEntity getSubmission(){return submission;} public int getVersionNumber(){return versionNumber;} public String getPayloadJson(){return payloadJson;} public Instant getCreatedAt(){return createdAt;} public User getCreatedBy(){return createdBy;}
}
