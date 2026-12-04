// Entite JPA MFA TOTP (A2.7 MVP).
package com.ong.se.identity.domain;
import java.time.Instant; import java.util.UUID;
import jakarta.persistence.*;
@Entity @Table(name = "user_mfa")
public class UserMfa {
    @Id @Column(name="user_id") private UUID userId;
    @OneToOne(fetch=FetchType.LAZY) @MapsId @JoinColumn(name="user_id") private User user;
    @Column(nullable=false, length=128) private String secret;
    @Column(nullable=false) private boolean enabled = false;
    @Column(name="verified_at") private Instant verifiedAt;
    @Column(name="recovery_code_hashes", columnDefinition="TEXT") private String recoveryCodeHashes;
    @Column(name="created_at", nullable=false) private Instant createdAt;
    @Column(name="updated_at", nullable=false) private Instant updatedAt;
    protected UserMfa() {}
    public UserMfa(User user, String secret){ this.user=user; this.userId=user.getId(); this.secret=secret; }
    @PrePersist void prePersist(){ Instant now=Instant.now(); if(createdAt==null) createdAt=now; updatedAt=now; }
    @PreUpdate void preUpdate(){ updatedAt=Instant.now(); }
    public UUID getUserId(){return userId;} public User getUser(){return user;} public String getSecret(){return secret;} public void setSecret(String secret){this.secret=secret;}
    public boolean isEnabled(){return enabled;} public void setEnabled(boolean enabled){this.enabled=enabled;}
    public Instant getVerifiedAt(){return verifiedAt;} public void setVerifiedAt(Instant verifiedAt){this.verifiedAt=verifiedAt;}
    public String getRecoveryCodeHashes(){return recoveryCodeHashes;} public void setRecoveryCodeHashes(String recoveryCodeHashes){this.recoveryCodeHashes=recoveryCodeHashes;}
}
