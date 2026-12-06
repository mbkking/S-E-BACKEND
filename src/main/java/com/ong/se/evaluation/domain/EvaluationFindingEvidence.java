// Entite JPA EvaluationFindingEvidence du module M7.
package com.ong.se.evaluation.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "evaluation_finding_evidence")
public class EvaluationFindingEvidence {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "finding_id", nullable = false)
    private EvaluationFinding finding;
    @Column(name = "document_id")
    private UUID documentId;
    @Column(length = 500)
    private String reference;
    @Column(length = 255)
    private String source;
    @Column(length = 255)
    private String title;
    @Column(columnDefinition = "TEXT")
    private String note;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EvaluationFindingEvidence() {
    }

    public EvaluationFindingEvidence(EvaluationFinding finding, UUID documentId) {
        this.finding = finding;
        this.documentId = documentId;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public EvaluationFinding getFinding() { return finding; }
    public UUID getDocumentId() { return documentId; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Instant getCreatedAt() { return createdAt; }
}
