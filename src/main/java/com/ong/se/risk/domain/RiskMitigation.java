// Entite JPA RiskMitigation du module M9.
package com.ong.se.risk.domain;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name="risk_mitigations")
public class RiskMitigation {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="risk_id", nullable=false) private Risk risk;
 @Column(nullable=false, columnDefinition="TEXT") private String description;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="owner_id") private User owner;
 @Column(name="due_date") private LocalDate dueDate;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private MitigationStatus status = MitigationStatus.PLANNED;
 @Column(name="created_at", nullable=false) private Instant createdAt; @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected RiskMitigation() {}
 public RiskMitigation(Risk risk, String description){ this.risk=risk; this.description=description; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public Risk getRisk(){return risk;} public String getDescription(){return description;} public void setDescription(String description){this.description=description;}
 public User getOwner(){return owner;} public void setOwner(User owner){this.owner=owner;} public LocalDate getDueDate(){return dueDate;} public void setDueDate(LocalDate dueDate){this.dueDate=dueDate;}
 public MitigationStatus getStatus(){return status;} public void setStatus(MitigationStatus status){this.status=status;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
