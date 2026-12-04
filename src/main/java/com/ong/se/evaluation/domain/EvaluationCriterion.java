// Entite JPA EvaluationCriterion du module M7.
package com.ong.se.evaluation.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="evaluation_criteria")
public class EvaluationCriterion {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="evaluation_id", nullable=false) private Evaluation evaluation;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private OecdCriterion criterion;
 @Column(columnDefinition="TEXT") private String analysis;
 @Column(length=30) private String rating;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected EvaluationCriterion() {}
 public EvaluationCriterion(Evaluation evaluation, OecdCriterion criterion){ this.evaluation=evaluation; this.criterion=criterion; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public Evaluation getEvaluation(){return evaluation;} public OecdCriterion getCriterion(){return criterion;}
 public String getAnalysis(){return analysis;} public void setAnalysis(String analysis){this.analysis=analysis;}
 public String getRating(){return rating;} public void setRating(String rating){this.rating=rating;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
