// Entite JPA Household du module M8.
package com.ong.se.beneficiary.domain;

import java.time.Instant;
import java.util.UUID;

import com.ong.se.organization.domain.Organization;
import com.ong.se.reference.domain.Village;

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
import jakarta.persistence.Version;

@Entity
@Table(name = "households")
public class Household {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;
    @Column(name = "household_code", length = 100)
    private String householdCode;
    @Column(name = "head_name", length = 255)
    private String headName;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "head_beneficiary_id")
    private Beneficiary headBeneficiary;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "village_id")
    private Village village;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private HouseholdStatus status = HouseholdStatus.ACTIVE;
    @Column(columnDefinition = "TEXT")
    private String notes;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @Version
    @Column(nullable = false)
    private long version;

    protected Household() {
    }

    public Household(Organization organization) {
        this.organization = organization;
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
        if (status == null) {
            status = HouseholdStatus.ACTIVE;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public String getHouseholdCode() { return householdCode; }
    public void setHouseholdCode(String householdCode) { this.householdCode = householdCode; }
    public String getHeadName() { return headName; }
    public void setHeadName(String headName) { this.headName = headName; }
    public Beneficiary getHeadBeneficiary() { return headBeneficiary; }
    public void setHeadBeneficiary(Beneficiary headBeneficiary) { this.headBeneficiary = headBeneficiary; }
    public Village getVillage() { return village; }
    public void setVillage(Village village) { this.village = village; }
    public HouseholdStatus getStatus() { return status; }
    public void setStatus(HouseholdStatus status) { this.status = status; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
