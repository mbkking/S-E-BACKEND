// Entite JPA EvaluationCriterion du module M7.
package com.ong.se.evaluation.domain;

import java.math.BigDecimal;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "evaluation_criteria")
public class EvaluationCriterion {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OecdCriterion criterion;
    @Column(columnDefinition = "TEXT")
    private String analysis;
    @Column(length = 30)
    private String rating;
    @Column(precision = 5, scale = 2, nullable = false)
    private BigDecimal weight = BigDecimal.ONE;
    @Column(name = "rating_value", precision = 4, scale = 2)
    private BigDecimal ratingValue;
    @Column(name = "verification_source", columnDefinition = "TEXT")
    private String verificationSource;
    @Column(columnDefinition = "TEXT")
    private String justification;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected EvaluationCriterion() {
    }

    public EvaluationCriterion(Evaluation evaluation, OecdCriterion criterion) {
        this.evaluation = evaluation;
        this.criterion = criterion;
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
    public String getAnalysis() { return analysis; }
    public void setAnalysis(String analysis) { this.analysis = analysis; }
    public String getRating() { return rating; }
    public void setRating(String rating) { this.rating = rating; }
    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }
    public BigDecimal getRatingValue() { return ratingValue; }
    public void setRatingValue(BigDecimal ratingValue) { this.ratingValue = ratingValue; }
    public String getVerificationSource() { return verificationSource; }
    public void setVerificationSource(String verificationSource) { this.verificationSource = verificationSource; }
    public String getJustification() { return justification; }
    public void setJustification(String justification) { this.justification = justification; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
