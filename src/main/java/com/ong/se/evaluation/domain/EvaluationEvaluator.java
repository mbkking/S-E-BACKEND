// Entite JPA EvaluationEvaluator du module M7 : equipe et evaluateurs.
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
@Table(name = "evaluation_evaluators")
public class EvaluationEvaluator {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluation_id", nullable = false)
    private Evaluation evaluation;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EvaluationEvaluatorRole role = EvaluationEvaluatorRole.MEMBER;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "added_by")
    private User addedBy;
    @Column(name = "added_at", nullable = false)
    private Instant addedAt;

    protected EvaluationEvaluator() {
    }

    public EvaluationEvaluator(Evaluation evaluation, User user, EvaluationEvaluatorRole role) {
        this.evaluation = evaluation;
        this.user = user;
        this.role = role;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (addedAt == null) {
            addedAt = Instant.now();
        }
    }

    public UUID getId() { return id; }
    public Evaluation getEvaluation() { return evaluation; }
    public User getUser() { return user; }
    public EvaluationEvaluatorRole getRole() { return role; }
    public void setRole(EvaluationEvaluatorRole role) { this.role = role; }
    public User getAddedBy() { return addedBy; }
    public void setAddedBy(User addedBy) { this.addedBy = addedBy; }
    public Instant getAddedAt() { return addedAt; }
}
