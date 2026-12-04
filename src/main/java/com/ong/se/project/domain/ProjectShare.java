// Entite JPA des partages projet (A1.2 MVP).
package com.ong.se.project.domain;
import java.time.Instant; import java.util.UUID;
import com.ong.se.identity.domain.User;
import jakarta.persistence.*;
@Entity @Table(name = "project_shares")
public class ProjectShare {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "project_id", nullable = false) private ProjectRef project;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id", nullable = false) private User user;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "granted_by") private User grantedBy;
    @Column(name = "read_only", nullable = false) private boolean readOnly = true;
    @Column(name = "expires_at") private Instant expiresAt;
    @Column(name = "revoked_at") private Instant revokedAt;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected ProjectShare() {}
    public ProjectShare(ProjectRef project, User user, User grantedBy, Instant expiresAt) { this.project = project; this.user = user; this.grantedBy = grantedBy; this.expiresAt = expiresAt; }
    @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = Instant.now(); }
    public UUID getId() { return id; }
    public ProjectRef getProject() { return project; }
    public User getUser() { return user; }
    public User getGrantedBy() { return grantedBy; }
    public boolean isReadOnly() { return readOnly; }
    public Instant getExpiresAt() { return expiresAt; }
    public Instant getRevokedAt() { return revokedAt; }
    public void setRevokedAt(Instant revokedAt) { this.revokedAt = revokedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isActive(Instant now) { return revokedAt == null && (expiresAt == null || expiresAt.isAfter(now)); }
}
