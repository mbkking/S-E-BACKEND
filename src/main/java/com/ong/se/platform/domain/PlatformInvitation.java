package com.ong.se.platform.domain;
import java.time.Instant; import java.util.UUID; import jakarta.persistence.*;
@Entity @Table(name="platform_invitations")
public class PlatformInvitation {
    @Id private UUID id;
    @Column(nullable=false) private String email;
    @Column(name="token_hash", nullable=false, unique=true) private String tokenHash;
    @Column(nullable=false) private String status = "PENDING";
    @Column(name="expires_at", nullable=false) private Instant expiresAt;
    @Column(name="invited_by_user_id") private UUID invitedByUserId;
    @Column(name="accepted_by_user_id") private UUID acceptedByUserId;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="accepted_at") private Instant acceptedAt;
    @Column(name="revoked_at") private Instant revokedAt;
    @Column(columnDefinition="TEXT") private String note;
    protected PlatformInvitation() {}
    public PlatformInvitation(String email, String tokenHash, Instant expiresAt, UUID invitedByUserId){ this.email=email; this.tokenHash=tokenHash; this.expiresAt=expiresAt; this.invitedByUserId=invitedByUserId; }
    @PrePersist void prePersist(){ if(id==null) id=UUID.randomUUID(); if(createdAt==null) createdAt=Instant.now(); if(status==null) status="PENDING"; }
    public UUID getId(){return id;} public String getEmail(){return email;} public String getTokenHash(){return tokenHash;} public String getStatus(){return status;} public void setStatus(String status){this.status=status;}
    public Instant getExpiresAt(){return expiresAt;} public UUID getInvitedByUserId(){return invitedByUserId;} public UUID getAcceptedByUserId(){return acceptedByUserId;} public void setAcceptedByUserId(UUID acceptedByUserId){this.acceptedByUserId=acceptedByUserId;}
    public Instant getCreatedAt(){return createdAt;} public Instant getAcceptedAt(){return acceptedAt;} public void setAcceptedAt(Instant acceptedAt){this.acceptedAt=acceptedAt;} public Instant getRevokedAt(){return revokedAt;} public void setRevokedAt(Instant revokedAt){this.revokedAt=revokedAt;} public String getNote(){return note;} public void setNote(String note){this.note=note;}
}
