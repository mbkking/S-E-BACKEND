// Entite JPA EvaluationFinding du module M7.
package com.ong.se.evaluation.domain;

import java.time.Instant;
import java.util.UUID;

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

@Entity
@Table(name = "evaluation_findings")
public class EvaluationFinding {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private OecdCriterion criterion;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "question_id")
    private EvaluationQuestion question;
    @Column(name = "finding_text", nullable = false, columnDefinition = "TEXT")
    private String findingText;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(columnDefinition = "TEXT")
    private String analysis;
    @Column(columnDefinition = "TEXT")
    private String source;
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private FindingImportance importance;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EvaluationFinding() {
    }

    public EvaluationFinding(Evaluation evaluation, String findingText) {
        this.evaluation = evaluation;
        this.findingText = findingText;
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
    public Evaluation getEvaluation() { return evaluation; }
    public OecdCriterion getCriterion() { return criterion; }
    public void setCriterion(OecdCriterion criterion) { this.criterion = criterion; }
    public EvaluationQuestion getQuestion() { return question; }
    public void setQuestion(EvaluationQuestion question) { this.question = question; }
    public String getFindingText() { return findingText; }
    public void setFindingText(String findingText) { this.findingText = findingText; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getAnalysis() { return analysis; }
    public void setAnalysis(String analysis) { this.analysis = analysis; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
    public FindingImportance getImportance() { return importance; }
    public void setImportance(FindingImportance importance) { this.importance = importance; }
    public Instant getCreatedAt() { return createdAt; }
}
