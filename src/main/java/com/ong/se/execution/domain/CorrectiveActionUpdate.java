// Entite JPA CorrectiveActionUpdate du module M5.
package com.ong.se.execution.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.identity.domain.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "corrective_action_updates")
public class CorrectiveActionUpdate {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "corrective_action_id", nullable = false)
    private CorrectiveAction correctiveAction;
    @Column(name = "progress_comment", columnDefinition = "TEXT")
    private String progressComment;
    @Column(name = "progress_percent")
    private Integer progressPercent;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CorrectiveActionStatus status;
    @Column(name = "update_type", length = 30)
    private String updateType;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence_document_ids", columnDefinition = "jsonb")
    private String evidenceDocumentIds;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected CorrectiveActionUpdate() {}
    public CorrectiveActionUpdate(CorrectiveAction correctiveAction) { this.correctiveAction = correctiveAction; }
    @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); if (createdAt == null) createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public CorrectiveAction getCorrectiveAction() { return correctiveAction; }
    public String getProgressComment() { return progressComment; }
    public void setProgressComment(String progressComment) { this.progressComment = progressComment; }
    public Integer getProgressPercent() { return progressPercent; }
    public void setProgressPercent(Integer progressPercent) { this.progressPercent = progressPercent; }
    public CorrectiveActionStatus getStatus() { return status; }
    public void setStatus(CorrectiveActionStatus status) { this.status = status; }
    public String getUpdateType() { return updateType; }
    public void setUpdateType(String updateType) { this.updateType = updateType; }
    public String getEvidenceDocumentIds() { return evidenceDocumentIds; }
    public void setEvidenceDocumentIds(String evidenceDocumentIds) { this.evidenceDocumentIds = evidenceDocumentIds; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public Instant getCreatedAt() { return createdAt; }
}
