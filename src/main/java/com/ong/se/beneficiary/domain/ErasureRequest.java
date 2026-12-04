// Entite JPA des demandes d effacement/anonymisation (A1.7 MVP).
package com.ong.se.beneficiary.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User; import jakarta.persistence.*;
@Entity @Table(name = "erasure_requests")
public class ErasureRequest {
    @Id private UUID id;
    @Column(name="subject_type", nullable=false, length=40) private String subjectType;
    @Column(name="subject_id", nullable=false) private UUID subjectId;
    @Column(columnDefinition="TEXT") private String reason;
    @Column(nullable=false, length=30) private String status = "PENDING";
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="requested_by") private User requestedBy;
    @Column(name="requested_at", nullable=false) private Instant requestedAt;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="approved_by") private User approvedBy;
    @Column(name="approved_at") private Instant approvedAt;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="executed_by") private User executedBy;
    @Column(name="executed_at") private Instant executedAt;
    @Column(name="result_note", columnDefinition="TEXT") private String resultNote;
    protected ErasureRequest() {}
    public ErasureRequest(String subjectType, UUID subjectId, String reason, User requestedBy){ this.subjectType=subjectType; this.subjectId=subjectId; this.reason=reason; this.requestedBy=requestedBy; }
    @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(requestedAt==null) requestedAt=Instant.now(); if(status==null) status="PENDING"; }
    public UUID getId(){return id;} public String getSubjectType(){return subjectType;} public UUID getSubjectId(){return subjectId;} public String getReason(){return reason;}
    public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public User getRequestedBy(){return requestedBy;} public Instant getRequestedAt(){return requestedAt;}
    public User getApprovedBy(){return approvedBy;} public void setApprovedBy(User approvedBy){this.approvedBy=approvedBy;}
    public Instant getApprovedAt(){return approvedAt;} public void setApprovedAt(Instant approvedAt){this.approvedAt=approvedAt;}
    public User getExecutedBy(){return executedBy;} public void setExecutedBy(User executedBy){this.executedBy=executedBy;}
    public Instant getExecutedAt(){return executedAt;} public void setExecutedAt(Instant executedAt){this.executedAt=executedAt;}
    public String getResultNote(){return resultNote;} public void setResultNote(String resultNote){this.resultNote=resultNote;}
}
