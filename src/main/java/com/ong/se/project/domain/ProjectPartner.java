// Entite JPA ProjectPartner.
package com.ong.se.project.domain;
import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="project_partners")
public class ProjectPartner {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="project_id", nullable=false) private ProjectRef project;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="partner_id", nullable=false) private Partner partner;
 @Column(length=100) private String role;
 @Column(name="start_date") private LocalDate startDate;
 @Column(name="end_date") private LocalDate endDate;
 @Column(nullable=false) private boolean active = true;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected ProjectPartner() {}
 public ProjectPartner(ProjectRef project, Partner partner){ this.project=project; this.partner=partner; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public ProjectRef getProject(){return project;} public Partner getPartner(){return partner;}
 public String getRole(){return role;} public void setRole(String role){this.role=role;}
 public LocalDate getStartDate(){return startDate;} public void setStartDate(LocalDate startDate){this.startDate=startDate;}
 public LocalDate getEndDate(){return endDate;} public void setEndDate(LocalDate endDate){this.endDate=endDate;}
 public boolean isActive(){return active;} public void setActive(boolean active){this.active=active;}
}
