// Entite JPA EvaluationFinding du module M7.
package com.ong.se.evaluation.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="evaluation_findings")
public class EvaluationFinding {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="evaluation_id", nullable=false) private Evaluation evaluation;
 @Enumerated(EnumType.STRING) @Column(length=30) private OecdCriterion criterion;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="question_id") private EvaluationQuestion question;
 @Column(name="finding_text", nullable=false, columnDefinition="TEXT") private String findingText;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected EvaluationFinding() {}
 public EvaluationFinding(Evaluation evaluation, String findingText){ this.evaluation=evaluation; this.findingText=findingText; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public Evaluation getEvaluation(){return evaluation;} public OecdCriterion getCriterion(){return criterion;} public void setCriterion(OecdCriterion criterion){this.criterion=criterion;}
 public EvaluationQuestion getQuestion(){return question;} public void setQuestion(EvaluationQuestion question){this.question=question;}
 public String getFindingText(){return findingText;} public void setFindingText(String findingText){this.findingText=findingText;} public Instant getCreatedAt(){return createdAt;}
}
