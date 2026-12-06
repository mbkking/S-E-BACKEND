// Entite JPA CorrectiveAction du module M5.
package com.ong.se.execution.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.ong.se.identity.domain.User;
import com.ong.se.project.domain.ProjectActivity;
import com.ong.se.project.domain.ProjectRef;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "corrective_actions")
public class CorrectiveAction {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private ProjectRef project;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "activity_id")
    private ProjectActivity activity;
    @Column(name = "risk_id")
    private UUID riskId;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;
    @Column(columnDefinition = "TEXT")
    private String cause;
    @Column(name = "action_description", nullable = false, columnDefinition = "TEXT")
    private String actionDescription;
    @Column(name = "recommendation_id")
    private UUID recommendationId;
    @Column(name = "progress_percent", nullable = false)
    private int progressPercent = 0;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence_document_ids", columnDefinition = "jsonb")
    private String evidenceDocumentIds;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;
    @Column(name = "due_date")
    private LocalDate dueDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CorrectiveActionPriority priority = CorrectiveActionPriority.MEDIUM;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CorrectiveActionStatus status = CorrectiveActionStatus.OPEN;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "verified_by")
    private User verifiedBy;
    @Column(name = "verified_at")
    private Instant verifiedAt;
    @Column(name = "verification_comment", columnDefinition = "TEXT")
    private String verificationComment;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "closed_by")
    private User closedBy;
    @Column(name = "closed_at")
    private Instant closedAt;
    @Column(name = "close_comment", columnDefinition = "TEXT")
    private String closeComment;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "close_evidence", columnDefinition = "jsonb")
    private String closeEvidence;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CorrectiveAction() {}
    public CorrectiveAction(ProjectRef project, String reason, String actionDescription) {
        this.project = project; this.reason = reason; this.actionDescription = actionDescription;
    }
    @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); Instant now = Instant.now(); if (createdAt == null) createdAt = now; if (updatedAt == null) updatedAt = createdAt; }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public ProjectRef getProject() { return project; }
    public ProjectActivity getActivity() { return activity; }
    public void setActivity(ProjectActivity activity) { this.activity = activity; }
    public UUID getRiskId() { return riskId; }
    public void setRiskId(UUID riskId) { this.riskId = riskId; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getCause() { return cause; }
    public void setCause(String cause) { this.cause = cause; }
    public String getActionDescription() { return actionDescription; }
    public void setActionDescription(String actionDescription) { this.actionDescription = actionDescription; }
    public UUID getRecommendationId() { return recommendationId; }
    public void setRecommendationId(UUID recommendationId) { this.recommendationId = recommendationId; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
    public String getEvidenceDocumentIds() { return evidenceDocumentIds; }
    public void setEvidenceDocumentIds(String evidenceDocumentIds) { this.evidenceDocumentIds = evidenceDocumentIds; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public CorrectiveActionPriority getPriority() { return priority; }
    public void setPriority(CorrectiveActionPriority priority) { this.priority = priority; }
    public CorrectiveActionStatus getStatus() { return status; }
    public void setStatus(CorrectiveActionStatus status) { this.status = status; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
    public User getVerifiedBy() { return verifiedBy; }
    public void setVerifiedBy(User verifiedBy) { this.verifiedBy = verifiedBy; }
    public Instant getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(Instant verifiedAt) { this.verifiedAt = verifiedAt; }
    public String getVerificationComment() { return verificationComment; }
    public void setVerificationComment(String verificationComment) { this.verificationComment = verificationComment; }
    public User getClosedBy() { return closedBy; }
    public void setClosedBy(User closedBy) { this.closedBy = closedBy; }
    public Instant getClosedAt() { return closedAt; }
    public void setClosedAt(Instant closedAt) { this.closedAt = closedAt; }
    public String getCloseComment() { return closeComment; }
    public void setCloseComment(String closeComment) { this.closeComment = closeComment; }
    public String getCloseEvidence() { return closeEvidence; }
    public void setCloseEvidence(String closeEvidence) { this.closeEvidence = closeEvidence; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
