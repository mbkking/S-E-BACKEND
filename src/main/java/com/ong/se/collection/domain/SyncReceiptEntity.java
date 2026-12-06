// Entite JPA SyncReceiptEntity du module M4.
package com.ong.se.collection.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name="sync_receipts")
public class SyncReceiptEntity {
 @Id private UUID id;
 @Column(name="device_id") private UUID deviceId;
 @Column(name="client_uuid", nullable=false, unique=true) private UUID clientUuid;
 @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="submission_id") private SubmissionEntity submission;
 @Column(name="project_id") private UUID projectId;
 @Column(name="owner_id") private UUID ownerId;
 @Enumerated(EnumType.STRING) @Column(nullable=false, length=20) private SyncReceiptStatus status;
 @Column(columnDefinition="TEXT") private String message;
 @Column(name="created_at", nullable=false) private Instant createdAt;
 protected SyncReceiptEntity(){}
 public SyncReceiptEntity(UUID deviceId, UUID clientUuid, SyncReceiptStatus status){ this.deviceId=deviceId; this.clientUuid=clientUuid; this.status=status; }
 @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); }
 public UUID getId(){return id;} public UUID getDeviceId(){return deviceId;} public UUID getClientUuid(){return clientUuid;} public SubmissionEntity getSubmission(){return submission;} public void setSubmission(SubmissionEntity submission){this.submission=submission;}
 public UUID getProjectId(){return projectId;} public void setProjectId(UUID projectId){this.projectId=projectId;}
 public UUID getOwnerId(){return ownerId;} public void setOwnerId(UUID ownerId){this.ownerId=ownerId;}
 public SyncReceiptStatus getStatus(){return status;} public void setStatus(SyncReceiptStatus status){this.status=status;} public String getMessage(){return message;} public void setMessage(String message){this.message=message;} public Instant getCreatedAt(){return createdAt;}
}
