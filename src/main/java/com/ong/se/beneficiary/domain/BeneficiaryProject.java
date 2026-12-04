// Entite JPA BeneficiaryProject du module M8.
package com.ong.se.beneficiary.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name="beneficiary_projects")
public class BeneficiaryProject {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="beneficiary_id", nullable=false) private Beneficiary beneficiary;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="project_id", nullable=false) private ProjectRef project;
 @Enumerated(EnumType.STRING) @Column(name="direct_indirect", nullable=false, length=20) private DirectIndirect directIndirect;
 @Column(name="registered_at", nullable=false) private Instant registeredAt;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 protected BeneficiaryProject() {}
 public BeneficiaryProject(Beneficiary beneficiary, ProjectRef project, DirectIndirect directIndirect){ this.beneficiary=beneficiary; this.project=project; this.directIndirect=directIndirect; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(registeredAt==null) registeredAt=Instant.now(); }
 public UUID getId(){return id;} public Beneficiary getBeneficiary(){return beneficiary;} public ProjectRef getProject(){return project;}
 public DirectIndirect getDirectIndirect(){return directIndirect;} public void setDirectIndirect(DirectIndirect directIndirect){this.directIndirect=directIndirect;}
 public Instant getRegisteredAt(){return registeredAt;} public User getCreatedBy(){return createdBy;} public void setCreatedBy(User createdBy){this.createdBy=createdBy;}
}
