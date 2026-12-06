// Entite JPA Risk du module M9.
package com.ong.se.risk.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User; import com.ong.se.organization.domain.Organization; import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name="risks")
public class Risk {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="project_id", nullable=false) private ProjectRef project;
 @Column(length=100) private String code;
 @Column(nullable=false, length=255) private String title;
 @Column(length=100) private String category;
 @Column(length=100) private String origin;
 @Column(name="zone_id") private UUID zoneId;
 @Column(columnDefinition="TEXT") private String description;
 @Column(nullable=false) private int probability;
 @Column(nullable=false) private int impact;
 @Column(nullable=false) private int criticality;
 @Column(name="residual_probability") private Integer residualProbability;
 @Column(name="residual_impact") private Integer residualImpact;
 @Column(name="residual_criticality") private Integer residualCriticality;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="owner_id") private User owner;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private RiskStatus status = RiskStatus.OPEN;
 @Column(name="activity_id") private UUID activityId;
 @Column(name="result_id") private UUID resultId;
 @Column(name="corrective_action_id") private UUID correctiveActionId;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="residual_risk_id") private Risk residualRisk;
 @Column(columnDefinition="TEXT") private String justification;
 @Column(name="identified_at") private Instant identifiedAt;
 @Column(name="reviewed_at") private Instant reviewedAt;
 @Column(name="closed_at") private Instant closedAt;
 @Version @Column(nullable=false) private long version;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected Risk() {}
 public Risk(ProjectRef project, String title, int probability, int impact){ this.project=project; this.title=title; this.probability=probability; this.impact=impact; this.criticality=probability*impact; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;}
 public ProjectRef getProject(){return project;}
 public Organization getOrganization(){return project == null ? null : project.getOrganization();}
 public String getCode(){return code;} public void setCode(String code){this.code=code;}
 public String getTitle(){return title;} public void setTitle(String title){this.title=title;}
 public String getCategory(){return category;} public void setCategory(String category){this.category=category;}
 public String getOrigin(){return origin;} public void setOrigin(String origin){this.origin=origin;}
 public UUID getZoneId(){return zoneId;} public void setZoneId(UUID zoneId){this.zoneId=zoneId;}
 public String getDescription(){return description;} public void setDescription(String description){this.description=description;}
 public int getProbability(){return probability;} public void setProbability(int probability){this.probability=probability;}
 public int getImpact(){return impact;} public void setImpact(int impact){this.impact=impact;}
 public int getCriticality(){return criticality;} public void setCriticality(int criticality){this.criticality=criticality;}
 public Integer getResidualProbability(){return residualProbability;} public void setResidualProbability(Integer residualProbability){this.residualProbability=residualProbability;}
 public Integer getResidualImpact(){return residualImpact;} public void setResidualImpact(Integer residualImpact){this.residualImpact=residualImpact;}
 public Integer getResidualCriticality(){return residualCriticality;} public void setResidualCriticality(Integer residualCriticality){this.residualCriticality=residualCriticality;}
 public User getOwner(){return owner;} public void setOwner(User owner){this.owner=owner;}
 public RiskStatus getStatus(){return status;} public void setStatus(RiskStatus status){this.status=status;}
 public UUID getActivityId(){return activityId;} public void setActivityId(UUID activityId){this.activityId=activityId;}
 public UUID getResultId(){return resultId;} public void setResultId(UUID resultId){this.resultId=resultId;}
 public UUID getCorrectiveActionId(){return correctiveActionId;} public void setCorrectiveActionId(UUID correctiveActionId){this.correctiveActionId=correctiveActionId;}
 public Risk getResidualRisk(){return residualRisk;} public void setResidualRisk(Risk residualRisk){this.residualRisk=residualRisk;}
 public String getJustification(){return justification;} public void setJustification(String justification){this.justification=justification;}
 public Instant getIdentifiedAt(){return identifiedAt;} public void setIdentifiedAt(Instant identifiedAt){this.identifiedAt=identifiedAt;}
 public Instant getReviewedAt(){return reviewedAt;} public void setReviewedAt(Instant reviewedAt){this.reviewedAt=reviewedAt;}
 public Instant getClosedAt(){return closedAt;} public void setClosedAt(Instant closedAt){this.closedAt=closedAt;}
 public long getVersion(){return version;} public void setVersion(long version){this.version=version;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
