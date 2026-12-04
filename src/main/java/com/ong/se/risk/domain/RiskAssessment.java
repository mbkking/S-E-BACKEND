// Entite JPA RiskAssessment du module M9.
package com.ong.se.risk.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="risk_assessments")
public class RiskAssessment {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="risk_id", nullable=false) private Risk risk;
 @Column(nullable=false) private int probability; @Column(nullable=false) private int impact; @Column(nullable=false) private int criticality;
 @Enumerated(EnumType.STRING) @Column(length=30) private RiskStatus status;
 @Column(columnDefinition="TEXT") private String comment;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="assessed_by") private User assessedBy;
 @Column(name="assessed_at", nullable=false) private Instant assessedAt;
 protected RiskAssessment() {}
 public RiskAssessment(Risk risk, int probability, int impact, int criticality){ this.risk=risk; this.probability=probability; this.impact=impact; this.criticality=criticality; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(assessedAt==null) assessedAt=Instant.now(); }
 public UUID getId(){return id;} public Risk getRisk(){return risk;} public int getProbability(){return probability;} public int getImpact(){return impact;} public int getCriticality(){return criticality;}
 public RiskStatus getStatus(){return status;} public void setStatus(RiskStatus status){this.status=status;} public String getComment(){return comment;} public void setComment(String comment){this.comment=comment;}
 public User getAssessedBy(){return assessedBy;} public void setAssessedBy(User assessedBy){this.assessedBy=assessedBy;} public Instant getAssessedAt(){return assessedAt;}
}
