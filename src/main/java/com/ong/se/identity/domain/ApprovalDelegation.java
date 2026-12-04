// Entite JPA des delegations d approbation (A2.6 MVP).
package com.ong.se.identity.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.project.domain.ProjectRef; import jakarta.persistence.*;
@Entity @Table(name = "approval_delegations")
public class ApprovalDelegation {
    @Id private UUID id;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="delegator_user_id", nullable=false) private User delegator;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="delegate_user_id", nullable=false) private User delegate;
    @ManyToOne(fetch=FetchType.LAZY) @JoinColumn(name="project_id") private ProjectRef project;
    @Column(name="module_code", nullable=false, length=60) private String moduleCode;
    @Column(name="starts_at", nullable=false) private Instant startsAt;
    @Column(name="ends_at", nullable=false) private Instant endsAt;
    @Column(name="reason", length=500) private String reason;
    @Column(name="revoked_at") private Instant revokedAt;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    protected ApprovalDelegation() {}
    public ApprovalDelegation(User delegator, User delegate, ProjectRef project, String moduleCode, Instant startsAt, Instant endsAt, String reason) {
        this.delegator=delegator; this.delegate=delegate; this.project=project; this.moduleCode=moduleCode; this.startsAt=startsAt; this.endsAt=endsAt; this.reason=reason;
    }
    @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); if(moduleCode==null) moduleCode="REPORT"; }
    public UUID getId(){return id;} public User getDelegator(){return delegator;} public User getDelegate(){return delegate;} public ProjectRef getProject(){return project;}
    public String getModuleCode(){return moduleCode;} public Instant getStartsAt(){return startsAt;} public Instant getEndsAt(){return endsAt;} public String getReason(){return reason;}
    public Instant getRevokedAt(){return revokedAt;} public void setRevokedAt(Instant revokedAt){this.revokedAt=revokedAt;} public Instant getCreatedAt(){return createdAt;}
    public boolean isActive(Instant now){ return revokedAt==null && !now.isBefore(startsAt) && !now.isAfter(endsAt); }
}
