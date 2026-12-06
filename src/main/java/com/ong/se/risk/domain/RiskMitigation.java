// Entite JPA RiskMitigation du module M9.
package com.ong.se.risk.domain;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="risk_mitigations")
public class RiskMitigation {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="risk_id", nullable=false) private Risk risk;
 @Column(nullable=false, columnDefinition="TEXT") private String description;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="owner_id") private User owner;
 @Column(name="due_date") private LocalDate dueDate;
 @Column(name="budget_amount", precision=19, scale=2) private BigDecimal budgetAmount;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private MitigationStatus status = MitigationStatus.PLANNED;
 @Column(name="progress", nullable=false) private int progress = 0;
 @Column(length=30) private String outcome;
 @Column(name="verified_at") private Instant verifiedAt;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="verified_by") private User verifiedBy;
 @Column(name="created_at", nullable=false) private Instant createdAt; @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected RiskMitigation() {}
 public RiskMitigation(Risk risk, String description){ this.risk=risk; this.description=description; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public Risk getRisk(){return risk;} public String getDescription(){return description;} public void setDescription(String description){this.description=description;}
 public User getOwner(){return owner;} public void setOwner(User owner){this.owner=owner;}
 public LocalDate getDueDate(){return dueDate;} public void setDueDate(LocalDate dueDate){this.dueDate=dueDate;}
 public BigDecimal getBudgetAmount(){return budgetAmount;} public void setBudgetAmount(BigDecimal budgetAmount){this.budgetAmount=budgetAmount;}
 public MitigationStatus getStatus(){return status;} public void setStatus(MitigationStatus status){this.status=status;}
 public int getProgress(){return progress;} public void setProgress(int progress){this.progress=progress;}
 public String getOutcome(){return outcome;} public void setOutcome(String outcome){this.outcome=outcome;}
 public Instant getVerifiedAt(){return verifiedAt;} public void setVerifiedAt(Instant verifiedAt){this.verifiedAt=verifiedAt;}
 public User getVerifiedBy(){return verifiedBy;} public void setVerifiedBy(User verifiedBy){this.verifiedBy=verifiedBy;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
