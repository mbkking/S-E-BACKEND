// Entite JPA Recommendation du module M7.
package com.ong.se.evaluation.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "recommendations")
public class Recommendation {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private OecdCriterion criterion;
    @Column(nullable = false, length = 255)
    private String title;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(name = "proposed_action", columnDefinition = "TEXT")
    private String proposedAction;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RecommendationPriority priority = RecommendationPriority.MEDIUM;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;
    @Column(name = "due_date")
    private LocalDate dueDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RecommendationStatus status = RecommendationStatus.OPEN;
    @Column(name = "progress_percent", nullable = false)
    private int progressPercent;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence_document_ids", columnDefinition = "jsonb")
    private String evidenceDocumentIds;
    @Column(name = "implementation_note", columnDefinition = "TEXT")
    private String implementationNote;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "finding_id")
    private EvaluationFinding finding;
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
    @Column(name = "closure_comment", columnDefinition = "TEXT")
    private String closureComment;
    @Column(name = "cancelled_reason", columnDefinition = "TEXT")
    private String cancelledReason;
    @Column(name = "last_progress_at")
    private Instant lastProgressAt;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Recommendation() {
    }

    public Recommendation(Evaluation evaluation, String title) {
        this.evaluation = evaluation;
        this.title = title;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = createdAt;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Evaluation getEvaluation() { return evaluation; }
    public OecdCriterion getCriterion() { return criterion; }
    public void setCriterion(OecdCriterion criterion) { this.criterion = criterion; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getProposedAction() { return proposedAction; }
    public void setProposedAction(String proposedAction) { this.proposedAction = proposedAction; }
    public RecommendationPriority getPriority() { return priority; }
    public void setPriority(RecommendationPriority priority) { this.priority = priority; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public LocalDate getDueDate() { return dueDate; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }
    public RecommendationStatus getStatus() { return status; }
    public void setStatus(RecommendationStatus status) { this.status = status; }
    public int getProgressPercent() { return progressPercent; }
    public void setProgressPercent(int progressPercent) { this.progressPercent = progressPercent; }
    public String getEvidenceDocumentIds() { return evidenceDocumentIds; }
    public void setEvidenceDocumentIds(String evidenceDocumentIds) { this.evidenceDocumentIds = evidenceDocumentIds; }
    public String getImplementationNote() { return implementationNote; }
    public void setImplementationNote(String implementationNote) { this.implementationNote = implementationNote; }
    public EvaluationFinding getFinding() { return finding; }
    public void setFinding(EvaluationFinding finding) { this.finding = finding; }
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
    public String getClosureComment() { return closureComment; }
    public void setClosureComment(String closureComment) { this.closureComment = closureComment; }
    public String getCancelledReason() { return cancelledReason; }
    public void setCancelledReason(String cancelledReason) { this.cancelledReason = cancelledReason; }
    public Instant getLastProgressAt() { return lastProgressAt; }
    public void setLastProgressAt(Instant lastProgressAt) { this.lastProgressAt = lastProgressAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
