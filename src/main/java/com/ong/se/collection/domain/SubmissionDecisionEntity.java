// Entite JPA SubmissionDecisionEntity du module M4.
package com.ong.se.collection.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="submission_decisions")
public class SubmissionDecisionEntity {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="submission_id", nullable=false) private SubmissionEntity submission;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private SubmissionDecisionType decision;
 @Column(columnDefinition="TEXT") private String reason;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="actor_id") private User actor;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected SubmissionDecisionEntity(){}
 public SubmissionDecisionEntity(SubmissionEntity submission, SubmissionDecisionType decision, String reason, User actor){ this.submission=submission; this.decision=decision; this.reason=reason; this.actor=actor; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public SubmissionEntity getSubmission(){return submission;} public SubmissionDecisionType getDecision(){return decision;} public String getReason(){return reason;} public User getActor(){return actor;} public Instant getCreatedAt(){return createdAt;}
}
