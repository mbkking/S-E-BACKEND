// Entite JPA Intervention du module M8.
package com.ong.se.beneficiary.domain;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode; import org.hibernate.type.SqlTypes;
import com.ong.se.identity.domain.User; import com.ong.se.project.domain.ProjectActivity; import com.ong.se.project.domain.ProjectRef;
import jakarta.persistence.*;
@Entity @Table(name="interventions")
public class Intervention {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="project_id", nullable=false) private ProjectRef project;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="beneficiary_id") private Beneficiary beneficiary;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="household_id") private Household household;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="activity_id") private ProjectActivity activity;
 @Column(nullable=false, length=100) private String type;
 @Enumerated(EnumType.STRING) @Column(name="direct_indirect", nullable=false, length=20) private DirectIndirect directIndirect;
 @Column(name="occurred_at", nullable=false) private LocalDate occurredAt;
 @Column(precision=19, scale=4) private BigDecimal quantity;
 @Column(length=50) private String unit;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private InterventionStatus status = InterventionStatus.DRAFT;
 @JdbcTypeCode(SqlTypes.JSON) @Column(name="evidence_document_ids", columnDefinition="jsonb", nullable=false) private String evidenceDocumentIds = "[]";
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 protected Intervention() {}
 public Intervention(ProjectRef project, String type, DirectIndirect directIndirect, LocalDate occurredAt){ this.project=project; this.type=type; this.directIndirect=directIndirect; this.occurredAt=occurredAt; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; if(evidenceDocumentIds==null) evidenceDocumentIds="[]"; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public ProjectRef getProject(){return project;} public Beneficiary getBeneficiary(){return beneficiary;} public void setBeneficiary(Beneficiary beneficiary){this.beneficiary=beneficiary;}
 public Household getHousehold(){return household;} public void setHousehold(Household household){this.household=household;} public ProjectActivity getActivity(){return activity;} public void setActivity(ProjectActivity activity){this.activity=activity;}
 public String getType(){return type;} public void setType(String type){this.type=type;} public DirectIndirect getDirectIndirect(){return directIndirect;} public void setDirectIndirect(DirectIndirect directIndirect){this.directIndirect=directIndirect;}
 public LocalDate getOccurredAt(){return occurredAt;} public void setOccurredAt(LocalDate occurredAt){this.occurredAt=occurredAt;} public BigDecimal getQuantity(){return quantity;} public void setQuantity(BigDecimal quantity){this.quantity=quantity;}
 public String getUnit(){return unit;} public void setUnit(String unit){this.unit=unit;} public InterventionStatus getStatus(){return status;} public void setStatus(InterventionStatus status){this.status=status;}
 public String getEvidenceDocumentIds(){return evidenceDocumentIds;} public void setEvidenceDocumentIds(String evidenceDocumentIds){this.evidenceDocumentIds=evidenceDocumentIds;}
 public User getCreatedBy(){return createdBy;} public void setCreatedBy(User createdBy){this.createdBy=createdBy;} public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;}
}
