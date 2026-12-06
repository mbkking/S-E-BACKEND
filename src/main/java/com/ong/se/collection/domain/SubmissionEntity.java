// Entite JPA SubmissionEntity du module M4.
package com.ong.se.collection.domain;
import java.math.BigDecimal; import java.time.Instant; import java.time.LocalDate; import java.util.UUID;
import com.ong.se.project.domain.ProjectRef; import com.ong.se.project.domain.ProjectZone; import com.ong.se.identity.domain.User; import com.ong.se.beneficiary.domain.Beneficiary;
import jakarta.persistence.*;
@Entity @Table(name="submissions")
public class SubmissionEntity {
 @Id private UUID id;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="project_id", nullable=false) private ProjectRef project;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="form_id", nullable=false) private FormEntity form;
 @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="form_version_id", nullable=false) private FormVersionEntity formVersion;
 @Column(name="client_uuid", nullable=false, unique=true) private UUID clientUuid;
 @Column(name="device_id") private UUID deviceId;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=30) private SubmissionStatus status = SubmissionStatus.DRAFT;
 @Column(precision=10, scale=7) private BigDecimal latitude;
 @Column(precision=10, scale=7) private BigDecimal longitude;
 @Column(name="client_created_at") private Instant clientCreatedAt;
 @Column(name="submitted_at") private Instant submittedAt;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="submitted_by") private User submittedBy;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="created_by") private User createdBy;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="assigned_to") private User assignedTo;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="zone_id") private ProjectZone zone;
 @Column(name="collection_date") private LocalDate collectionDate;
 @Column(name="respondent_type", length=30) private String respondentType;
 @Column(name="respondent_ref", length=255) private String respondentRef;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="beneficiary_id") private Beneficiary beneficiary;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 @Column(name="updated_at", nullable=false) private Instant updatedAt;
 @Version @Column(nullable=false) private long version;
 protected SubmissionEntity(){}
 public SubmissionEntity(ProjectRef project, FormEntity form, FormVersionEntity formVersion, UUID clientUuid){ this.project=project; this.form=form; this.formVersion=formVersion; this.clientUuid=clientUuid; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); Instant now=Instant.now(); if(createdAt==null) createdAt=now; if(updatedAt==null) updatedAt=createdAt; }
 @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
 public UUID getId(){return id;} public ProjectRef getProject(){return project;} public FormEntity getForm(){return form;} public FormVersionEntity getFormVersion(){return formVersion;} public UUID getClientUuid(){return clientUuid;}
 public UUID getDeviceId(){return deviceId;} public void setDeviceId(UUID deviceId){this.deviceId=deviceId;} public SubmissionStatus getStatus(){return status;} public void setStatus(SubmissionStatus status){this.status=status;}
 public BigDecimal getLatitude(){return latitude;} public void setLatitude(BigDecimal latitude){this.latitude=latitude;} public BigDecimal getLongitude(){return longitude;} public void setLongitude(BigDecimal longitude){this.longitude=longitude;}
 public Instant getClientCreatedAt(){return clientCreatedAt;} public void setClientCreatedAt(Instant clientCreatedAt){this.clientCreatedAt=clientCreatedAt;}
 public Instant getSubmittedAt(){return submittedAt;} public void setSubmittedAt(Instant submittedAt){this.submittedAt=submittedAt;} public User getSubmittedBy(){return submittedBy;} public void setSubmittedBy(User submittedBy){this.submittedBy=submittedBy;}
 public User getCreatedBy(){return createdBy;} public void setCreatedBy(User createdBy){this.createdBy=createdBy;} public User getAssignedTo(){return assignedTo;} public void setAssignedTo(User assignedTo){this.assignedTo=assignedTo;}
 public ProjectZone getZone(){return zone;} public void setZone(ProjectZone zone){this.zone=zone;} public LocalDate getCollectionDate(){return collectionDate;} public void setCollectionDate(LocalDate collectionDate){this.collectionDate=collectionDate;}
 public String getRespondentType(){return respondentType;} public void setRespondentType(String respondentType){this.respondentType=respondentType;} public String getRespondentRef(){return respondentRef;} public void setRespondentRef(String respondentRef){this.respondentRef=respondentRef;}
 public Beneficiary getBeneficiary(){return beneficiary;} public void setBeneficiary(Beneficiary beneficiary){this.beneficiary=beneficiary;}
 public Instant getCreatedAt(){return createdAt;} public Instant getUpdatedAt(){return updatedAt;} public long getVersion(){return version;}
}
