// Entite JPA EvaluationQuestion du module M7.
package com.ong.se.evaluation.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="evaluation_questions")
public class EvaluationQuestion {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="evaluation_id", nullable=false) private Evaluation evaluation;
 @Column(name="question_text", nullable=false, columnDefinition="TEXT") private String questionText;
 @Enumerated(EnumType.STRING) @Column(length=30) private OecdCriterion criterion;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected EvaluationQuestion() {}
 public EvaluationQuestion(Evaluation evaluation, String questionText){ this.evaluation=evaluation; this.questionText=questionText; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public Evaluation getEvaluation(){return evaluation;} public String getQuestionText(){return questionText;} public void setQuestionText(String questionText){this.questionText=questionText;}
 public OecdCriterion getCriterion(){return criterion;} public void setCriterion(OecdCriterion criterion){this.criterion=criterion;} public Instant getCreatedAt(){return createdAt;}
}
