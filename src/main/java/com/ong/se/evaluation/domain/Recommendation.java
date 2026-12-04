// Entite JPA Recommendation du module M7.
package com.ong.se.evaluation.domain;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="recommendations")
public class Recommendation {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="evaluation_id", nullable=false) private Evaluation evaluation;
 @Enumerated(EnumType.STRING) @Column(length=30) private OecdCriterion criterion;
 @Column(nullable=false, length=255) private String title;
 @Column(columnDefinition="TEXT") private String description;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private RecommendationPriority priority = RecommendationPriority.MEDIUM;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="owner_id") private User owner;
 @Column(name="due_date") private LocalDate dueDate;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private RecommendationStatus status = RecommendationStatus.OPEN;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="verified_by") private User verifiedBy;
 @Column(name="verified_at") private Instant verifiedAt;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected Recommendation() {}
 public Recommendation(Evaluation evaluation, String title){ this.evaluation=evaluation; this.title=title; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public Evaluation getEvaluation(){return evaluation;} public OecdCriterion getCriterion(){return criterion;} public void setCriterion(OecdCriterion criterion){this.criterion=criterion;}
 public String getTitle(){return title;} public void setTitle(String title){this.title=title;} public String getDescription(){return description;} public void setDescription(String description){this.description=description;}
 public RecommendationPriority getPriority(){return priority;} public void setPriority(RecommendationPriority priority){this.priority=priority;}
 public User getOwner(){return owner;} public void setOwner(User owner){this.owner=owner;} public LocalDate getDueDate(){return dueDate;} public void setDueDate(LocalDate dueDate){this.dueDate=dueDate;}
 public RecommendationStatus getStatus(){return status;} public void setStatus(RecommendationStatus status){this.status=status;}
 public User getVerifiedBy(){return verifiedBy;} public void setVerifiedBy(User verifiedBy){this.verifiedBy=verifiedBy;}
 public Instant getVerifiedAt(){return verifiedAt;} public void setVerifiedAt(Instant verifiedAt){this.verifiedAt=verifiedAt;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
