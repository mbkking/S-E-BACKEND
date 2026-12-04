// Entite JPA Evaluation du module M7.
package com.ong.se.evaluation.domain;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import com.ong.se.identity.domain.User; import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name="evaluations")
public class Evaluation {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="project_id", nullable=false) private ProjectRef project;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private EvaluationType type;
 @Column(nullable=false, length=255) private String title;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private EvaluationStatus status = EvaluationStatus.PLANNED;
 @Column(name="planned_start") private LocalDate plannedStart;
 @Column(name="planned_end") private LocalDate plannedEnd;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="lead_evaluator_id") private User leadEvaluator;
 @Column(columnDefinition="TEXT") private String scope;
 @Column(name="submitted_at") private Instant submittedAt;
 @Column(name="approved_at") private Instant approvedAt;
 @Column(name="published_at") private Instant publishedAt;
 @Column(name="version_number", nullable=false) private int versionNumber = 1;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected Evaluation() {}
 public Evaluation(ProjectRef project, EvaluationType type, String title){ this.project=project; this.type=type; this.title=title; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public ProjectRef getProject(){return project;} public EvaluationType getType(){return type;} public void setType(EvaluationType type){this.type=type;}
 public String getTitle(){return title;} public void setTitle(String title){this.title=title;} public EvaluationStatus getStatus(){return status;} public void setStatus(EvaluationStatus status){this.status=status;}
 public LocalDate getPlannedStart(){return plannedStart;} public void setPlannedStart(LocalDate plannedStart){this.plannedStart=plannedStart;}
 public LocalDate getPlannedEnd(){return plannedEnd;} public void setPlannedEnd(LocalDate plannedEnd){this.plannedEnd=plannedEnd;}
 public User getLeadEvaluator(){return leadEvaluator;} public void setLeadEvaluator(User leadEvaluator){this.leadEvaluator=leadEvaluator;}
 public String getScope(){return scope;} public void setScope(String scope){this.scope=scope;}
 public Instant getSubmittedAt(){return submittedAt;} public void setSubmittedAt(Instant submittedAt){this.submittedAt=submittedAt;}
 public Instant getApprovedAt(){return approvedAt;} public void setApprovedAt(Instant approvedAt){this.approvedAt=approvedAt;}
 public Instant getPublishedAt(){return publishedAt;} public void setPublishedAt(Instant publishedAt){this.publishedAt=publishedAt;}
 public int getVersionNumber(){return versionNumber;} public void setVersionNumber(int versionNumber){this.versionNumber=versionNumber;}
 public User getCreatedBy(){return createdBy;} public void setCreatedBy(User createdBy){this.createdBy=createdBy;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
