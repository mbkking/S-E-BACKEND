// Entite JPA EvaluationReportVersion du module M7 : version publiee du rapport.
package com.ong.se.evaluation.domain;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.ong.se.identity.domain.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "evaluation_report_versions")
public class EvaluationReportVersion {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;
    @Column(name = "version_number", nullable = false)
    private int versionNumber;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "published_by")
    private User publishedBy;
    @Column(name = "published_at", nullable = false)
    private Instant publishedAt;
    @Column(name = "document_id")
    private UUID documentId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private String snapshot;
    @Column(columnDefinition = "TEXT")
    private String comment;

    protected EvaluationReportVersion() {
    }

    public EvaluationReportVersion(Evaluation evaluation, int versionNumber, User publishedBy,
            Instant publishedAt, UUID documentId, String snapshot, String comment) {
        this.evaluation = evaluation;
        this.versionNumber = versionNumber;
        this.publishedBy = publishedBy;
        this.publishedAt = publishedAt;
        this.documentId = documentId;
        this.snapshot = snapshot;
        this.comment = comment;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (publishedAt == null) {
            publishedAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public Evaluation getEvaluation() { return evaluation; }
    public int getVersionNumber() { return versionNumber; }
    public User getPublishedBy() { return publishedBy; }
    public Instant getPublishedAt() { return publishedAt; }
    public UUID getDocumentId() { return documentId; }
    public String getSnapshot() { return snapshot; }
    public String getComment() { return comment; }
}
