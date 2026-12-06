// Entite JPA EvaluationQuestion du module M7.
package com.ong.se.evaluation.domain;

import java.math.BigDecimal;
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
@Table(name = "evaluation_questions")
public class EvaluationQuestion {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;
    @Column(name = "question_text", nullable = false, columnDefinition = "TEXT")
    private String questionText;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private OecdCriterion criterion;
    @Enumerated(EnumType.STRING)
    @Column(name = "response_type", nullable = false, length = 30)
    private EvaluationResponseType responseType = EvaluationResponseType.TEXT;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String options;
    @Column(precision = 5, scale = 2, nullable = false)
    private BigDecimal weight = BigDecimal.ONE;
    @Column(nullable = false)
    private boolean required;
    @Column(name = "verification_source", columnDefinition = "TEXT")
    private String verificationSource;
    @Column(columnDefinition = "TEXT")
    private String guidance;
    @Column(name = "response_text", columnDefinition = "TEXT")
    private String responseText;
    @Column(name = "response_value", precision = 18, scale = 4)
    private BigDecimal responseValue;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "response_options", columnDefinition = "jsonb")
    private String responseOptions;
    @Column(name = "response_justification", columnDefinition = "TEXT")
    private String responseJustification;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responded_by")
    private User respondedBy;
    @Column(name = "responded_at")
    private Instant respondedAt;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EvaluationQuestion() {
    }

    public EvaluationQuestion(Evaluation evaluation, String questionText) {
        this.evaluation = evaluation;
        this.questionText = questionText;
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
    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }
    public OecdCriterion getCriterion() { return criterion; }
    public void setCriterion(OecdCriterion criterion) { this.criterion = criterion; }
    public EvaluationResponseType getResponseType() { return responseType; }
    public void setResponseType(EvaluationResponseType responseType) { this.responseType = responseType; }
    public String getOptions() { return options; }
    public void setOptions(String options) { this.options = options; }
    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }
    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
    public String getVerificationSource() { return verificationSource; }
    public void setVerificationSource(String verificationSource) { this.verificationSource = verificationSource; }
    public String getGuidance() { return guidance; }
    public void setGuidance(String guidance) { this.guidance = guidance; }
    public String getResponseText() { return responseText; }
    public void setResponseText(String responseText) { this.responseText = responseText; }
    public BigDecimal getResponseValue() { return responseValue; }
    public void setResponseValue(BigDecimal responseValue) { this.responseValue = responseValue; }
    public String getResponseOptions() { return responseOptions; }
    public void setResponseOptions(String responseOptions) { this.responseOptions = responseOptions; }
    public String getResponseJustification() { return responseJustification; }
    public void setResponseJustification(String responseJustification) { this.responseJustification = responseJustification; }
    public User getRespondedBy() { return respondedBy; }
    public void setRespondedBy(User respondedBy) { this.respondedBy = respondedBy; }
    public Instant getRespondedAt() { return respondedAt; }
    public void setRespondedAt(Instant respondedAt) { this.respondedAt = respondedAt; }
    public Instant getCreatedAt() { return createdAt; }
}
