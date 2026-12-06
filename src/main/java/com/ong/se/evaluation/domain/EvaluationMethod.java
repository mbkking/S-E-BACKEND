// Entite JPA EvaluationMethod du module M7.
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
@Table(name = "evaluation_methods")
public class EvaluationMethod {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String method;
    @Column(columnDefinition = "TEXT")
    private String sampling;
    @Column(columnDefinition = "TEXT")
    private String description;
    @Column(name = "verification_source", columnDefinition = "TEXT")
    private String verificationSource;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected EvaluationMethod() {
    }

    public EvaluationMethod(Evaluation evaluation, String method) {
        this.evaluation = evaluation;
        this.method = method;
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
    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }
    public String getSampling() { return sampling; }
    public void setSampling(String sampling) { this.sampling = sampling; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getVerificationSource() { return verificationSource; }
    public void setVerificationSource(String verificationSource) { this.verificationSource = verificationSource; }
    public Instant getCreatedAt() { return createdAt; }
}
