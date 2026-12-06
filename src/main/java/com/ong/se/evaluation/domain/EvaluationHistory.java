// Entite JPA EvaluationHistory du module M7 : historique du workflow.
package com.ong.se.evaluation.domain;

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

@Entity
@Table(name = "evaluation_history")
public class EvaluationHistory {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;
    @Column(nullable = false, length = 40)
    private String action;
    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 30)
    private EvaluationStatus fromStatus;
    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", length = 30)
    private EvaluationStatus toStatus;
    @Column(columnDefinition = "TEXT")
    private String comment;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "actor_id")
    private User actor;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected EvaluationHistory() {
    }

    public EvaluationHistory(Evaluation evaluation, String action, EvaluationStatus fromStatus,
            EvaluationStatus toStatus, String comment, User actor) {
        this.evaluation = evaluation;
        this.action = action;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.comment = comment;
        this.actor = actor;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (occurredAt == null) {
            occurredAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public Evaluation getEvaluation() { return evaluation; }
    public String getAction() { return action; }
    public EvaluationStatus getFromStatus() { return fromStatus; }
    public EvaluationStatus getToStatus() { return toStatus; }
    public String getComment() { return comment; }
    public User getActor() { return actor; }
    public Instant getOccurredAt() { return occurredAt; }
}
