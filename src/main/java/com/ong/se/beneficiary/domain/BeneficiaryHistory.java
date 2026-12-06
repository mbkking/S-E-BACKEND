// Entite JPA BeneficiaryHistory du module M8 : historique append-only.
package com.ong.se.beneficiary.domain;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.ong.se.organization.domain.Organization;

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
@Table(name = "beneficiary_history")
public class BeneficiaryHistory {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;
    @Enumerated(EnumType.STRING)
    @Column(name = "subject_type", nullable = false, length = 30)
    private BeneficiaryHistorySubjectType subjectType;
    @Column(name = "subject_id", nullable = false)
    private UUID subjectId;
    @Column(nullable = false, length = 60)
    private String action;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private String details = "{}";
    @Column(name = "actor_id")
    private UUID actorId;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected BeneficiaryHistory() {
    }

    public BeneficiaryHistory(Organization organization, BeneficiaryHistorySubjectType subjectType,
            UUID subjectId, String action, String details, UUID actorId) {
        this.organization = organization;
        this.subjectType = subjectType;
        this.subjectId = subjectId;
        this.action = action;
        this.details = details;
        this.actorId = actorId;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (occurredAt == null) {
            occurredAt = Instant.now();
        }
        if (details == null) {
            details = "{}";
        }
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public BeneficiaryHistorySubjectType getSubjectType() { return subjectType; }
    public UUID getSubjectId() { return subjectId; }
    public String getAction() { return action; }
    public String getDetails() { return details; }
    public UUID getActorId() { return actorId; }
    public Instant getOccurredAt() { return occurredAt; }
}
