// Entite JPA EvaluationMethod du module M7.
package com.ong.se.evaluation.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="evaluation_methods")
public class EvaluationMethod {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="evaluation_id", nullable=false) private Evaluation evaluation;
 @Column(nullable=false, columnDefinition="TEXT") private String method;
 @Column(columnDefinition="TEXT") private String sampling;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected EvaluationMethod() {}
 public EvaluationMethod(Evaluation evaluation, String method){ this.evaluation=evaluation; this.method=method; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public Evaluation getEvaluation(){return evaluation;} public String getMethod(){return method;} public void setMethod(String method){this.method=method;}
 public String getSampling(){return sampling;} public void setSampling(String sampling){this.sampling=sampling;} public Instant getCreatedAt(){return createdAt;}
}
