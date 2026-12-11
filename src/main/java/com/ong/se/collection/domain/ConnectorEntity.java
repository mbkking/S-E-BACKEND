// Entite JPA ConnectorEntity : connecteur KoboToolbox / ODK Central vers un formulaire M4 (B43).
package com.ong.se.collection.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.identity.domain.User;

import jakarta.persistence.*;

@Entity @Table(name = "collection_connectors")
public class ConnectorEntity {

    public enum Provider { KOBO, ODK_CENTRAL }

    @Id private UUID id;
    @Column(name = "organization_id", nullable = false) private UUID organizationId;
    @Column(name = "project_id", nullable = false) private UUID projectId;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "form_id", nullable = false) private FormEntity form;
    @Column(nullable = false, length = 160) private String name;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private Provider provider;
    @Column(name = "server_url", nullable = false, length = 500) private String serverUrl;
    @Column(name = "source_ref", nullable = false, length = 200) private String sourceRef;
    @Column(length = 200) private String username;
    @Column(name = "secret_encrypted", nullable = false, columnDefinition = "TEXT") private String secretEncrypted;
    @Column(name = "field_mapping", nullable = false, columnDefinition = "TEXT") private String fieldMapping = "{}";
    @Column(nullable = false) private boolean active = true;
    @Column(name = "auto_sync", nullable = false) private boolean autoSync;
    @Column(name = "last_sync_at") private Instant lastSyncAt;
    @Column(name = "last_cursor", length = 80) private String lastCursor;
    @Column(name = "last_status", length = 20) private String lastStatus;
    @Column(name = "last_message", columnDefinition = "TEXT") private String lastMessage;
    @Column(name = "last_imported", nullable = false) private int lastImported;
    @Column(name = "last_duplicates", nullable = false) private int lastDuplicates;
    @Column(name = "last_errors", nullable = false) private int lastErrors;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "created_by") private User createdBy;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Version private long version;

    protected ConnectorEntity() {}

    public ConnectorEntity(UUID organizationId, UUID projectId, FormEntity form, Provider provider, User createdBy) {
        this.organizationId = organizationId;
        this.projectId = projectId;
        this.form = form;
        this.provider = provider;
        this.createdBy = createdBy;
    }

    @PrePersist void prePersist() {
        if (id == null) id = UUID.randomUUID();
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }

    /** Enregistre le resultat d'une synchronisation. */
    public void recordSync(String status, String message, int imported, int duplicates, int errors, String cursor) {
        this.lastSyncAt = Instant.now();
        this.lastStatus = status;
        this.lastMessage = message;
        this.lastImported = imported;
        this.lastDuplicates = duplicates;
        this.lastErrors = errors;
        if (cursor != null) this.lastCursor = cursor;
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public UUID getProjectId() { return projectId; }
    public FormEntity getForm() { return form; }
    public void setForm(FormEntity form) { this.form = form; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Provider getProvider() { return provider; }
    public String getServerUrl() { return serverUrl; }
    public void setServerUrl(String serverUrl) { this.serverUrl = serverUrl; }
    public String getSourceRef() { return sourceRef; }
    public void setSourceRef(String sourceRef) { this.sourceRef = sourceRef; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getSecretEncrypted() { return secretEncrypted; }
    public void setSecretEncrypted(String secretEncrypted) { this.secretEncrypted = secretEncrypted; }
    public String getFieldMapping() { return fieldMapping; }
    public void setFieldMapping(String fieldMapping) { this.fieldMapping = fieldMapping; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public boolean isAutoSync() { return autoSync; }
    public void setAutoSync(boolean autoSync) { this.autoSync = autoSync; }
    public Instant getLastSyncAt() { return lastSyncAt; }
    public String getLastCursor() { return lastCursor; }
    public void resetCursor() { this.lastCursor = null; }
    public String getLastStatus() { return lastStatus; }
    public String getLastMessage() { return lastMessage; }
    public int getLastImported() { return lastImported; }
    public int getLastDuplicates() { return lastDuplicates; }
    public int getLastErrors() { return lastErrors; }
    public User getCreatedBy() { return createdBy; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
