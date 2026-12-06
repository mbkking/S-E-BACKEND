// Entite JPA DuplicateCase du module M8.
package com.ong.se.beneficiary.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.ong.se.identity.domain.User;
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
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

@Entity
@Table(name = "duplicate_cases")
public class DuplicateCase {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "beneficiary_id", nullable = false)
    private Beneficiary beneficiary;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidate_beneficiary_id", nullable = false)
    private Beneficiary candidate;
    @Column(precision = 5, scale = 2)
    private BigDecimal score;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "score_reasons", columnDefinition = "jsonb", nullable = false)
    private String scoreReasons = "[]";
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DuplicateCaseStatus status = DuplicateCaseStatus.OPEN;
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private DuplicateResolution resolution;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "survivor_id")
    private Beneficiary survivor;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "merged_beneficiary_id")
    private Beneficiary mergedBeneficiary;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "resolved_by")
    private User resolvedBy;
    @Column(name = "resolved_at")
    private Instant resolvedAt;
    @Column(columnDefinition = "TEXT")
    private String note;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected DuplicateCase() {
    }

    public DuplicateCase(Organization organization, Beneficiary beneficiary, Beneficiary candidate) {
        this.organization = organization;
        this.beneficiary = beneficiary;
        this.candidate = candidate;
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
        if (scoreReasons == null) {
            scoreReasons = "[]";
        }
        if (status == null) {
            status = DuplicateCaseStatus.OPEN;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public Beneficiary getBeneficiary() { return beneficiary; }
    public Beneficiary getCandidate() { return candidate; }
    public BigDecimal getScore() { return score; }
    public void setScore(BigDecimal score) { this.score = score; }
    public String getScoreReasons() { return scoreReasons; }
    public void setScoreReasons(String scoreReasons) { this.scoreReasons = scoreReasons; }
    public DuplicateCaseStatus getStatus() { return status; }
    public void setStatus(DuplicateCaseStatus status) { this.status = status; }
    public DuplicateResolution getResolution() { return resolution; }
    public void setResolution(DuplicateResolution resolution) { this.resolution = resolution; }
    public Beneficiary getSurvivor() { return survivor; }
    public void setSurvivor(Beneficiary survivor) { this.survivor = survivor; }
    public Beneficiary getMergedBeneficiary() { return mergedBeneficiary; }
    public void setMergedBeneficiary(Beneficiary mergedBeneficiary) { this.mergedBeneficiary = mergedBeneficiary; }
    public User getResolvedBy() { return resolvedBy; }
    public void setResolvedBy(User resolvedBy) { this.resolvedBy = resolvedBy; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
