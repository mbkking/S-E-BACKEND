// Entite JPA ActivityProgress du module M5.
package com.ong.se.execution.domain;

import java.math.BigDecimal;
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
@Table(name = "activity_progress")
public class ActivityProgress {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private ProjectRef project;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private ProjectActivity activity;
    @Column(name = "quantity_completed", precision = 19, scale = 2)
    private BigDecimal quantityCompleted;
    @Column(length = 50)
    private String unit;
    @Column(name = "reported_at", nullable = false)
    private LocalDate reportedAt;
    @Column(columnDefinition = "TEXT")
    private String comment;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProgressStatus status = ProgressStatus.DRAFT;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_by")
    private User reportedBy;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "validated_by")
    private User validatedBy;
    @Column(name = "validated_at")
    private Instant validatedAt;
    @Column(name = "submitted_at")
    private Instant submittedAt;
    @Column(name = "decision_comment", columnDefinition = "TEXT")
    private String decisionComment;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "evidence_document_ids", columnDefinition = "jsonb")
    private String evidenceDocumentIds;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "corrective_of_progress_id")
    private ActivityProgress correctiveOf;
    @Column(name = "version_number", nullable = false)
    private int versionNumber = 1;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected ActivityProgress() {}
    public ActivityProgress(ProjectRef project, ProjectActivity activity, LocalDate reportedAt) {
        this.project = project; this.activity = activity; this.reportedAt = reportedAt;
    }
    @PrePersist void prePersist() { if (id == null) id = UUID.randomUUID(); Instant now = Instant.now(); if (createdAt == null) createdAt = now; if (updatedAt == null) updatedAt = createdAt; }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }

    public UUID getId() { return id; }
    public ProjectRef getProject() { return project; }
    public ProjectActivity getActivity() { return activity; }
    public BigDecimal getQuantityCompleted() { return quantityCompleted; }
    public void setQuantityCompleted(BigDecimal quantityCompleted) { this.quantityCompleted = quantityCompleted; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public LocalDate getReportedAt() { return reportedAt; }
    public void setReportedAt(LocalDate reportedAt) { this.reportedAt = reportedAt; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public ProgressStatus getStatus() { return status; }
    public void setStatus(ProgressStatus status) { this.status = status; }
    public User getReportedBy() { return reportedBy; }
    public void setReportedBy(User reportedBy) { this.reportedBy = reportedBy; }
    public User getValidatedBy() { return validatedBy; }
    public void setValidatedBy(User validatedBy) { this.validatedBy = validatedBy; }
    public Instant getValidatedAt() { return validatedAt; }
    public void setValidatedAt(Instant validatedAt) { this.validatedAt = validatedAt; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
    public String getDecisionComment() { return decisionComment; }
    public void setDecisionComment(String decisionComment) { this.decisionComment = decisionComment; }
    public String getEvidenceDocumentIds() { return evidenceDocumentIds; }
    public void setEvidenceDocumentIds(String evidenceDocumentIds) { this.evidenceDocumentIds = evidenceDocumentIds; }
    public ActivityProgress getCorrectiveOf() { return correctiveOf; }
    public void setCorrectiveOf(ActivityProgress correctiveOf) { this.correctiveOf = correctiveOf; }
    public int getVersionNumber() { return versionNumber; }
    public void setVersionNumber(int versionNumber) { this.versionNumber = versionNumber; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
