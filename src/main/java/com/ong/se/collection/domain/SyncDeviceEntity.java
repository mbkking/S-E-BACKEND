// Entite JPA SyncDeviceEntity : proprietaire d'un appareil de collecte offline (M4).
package com.ong.se.collection.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.identity.domain.User;

import jakarta.persistence.*;

@Entity @Table(name = "sync_devices")
public class SyncDeviceEntity {
    @Id @Column(name = "device_id") private UUID deviceId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "owner_id", nullable = false) private User owner;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "last_seen_at", nullable = false) private Instant lastSeenAt;

    protected SyncDeviceEntity() {}

    public SyncDeviceEntity(UUID deviceId, User owner) { this.deviceId = deviceId; this.owner = owner; }

    @PrePersist void prePersist() {
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        if (lastSeenAt == null) lastSeenAt = now;
    }

    public UUID getDeviceId() { return deviceId; }
    public User getOwner() { return owner; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getLastSeenAt() { return lastSeenAt; }
    public void touch() { this.lastSeenAt = Instant.now(); }
}
