// Entite JPA Beneficiary du module M8.
package com.ong.se.beneficiary.domain;

import java.time.Instant;
import java.time.LocalDate;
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
@Table(name = "beneficiaries")
public class Beneficiary {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organization_id", nullable = false)
    private Organization organization;
    @Column(name = "full_name", nullable = false, length = 255)
    private String fullName;
    @Column(name = "birth_date")
    private LocalDate birthDate;
    @Column(name = "age_years")
    private Integer ageYears;
    @Column(length = 30)
    private String gender;
    @Column(length = 50)
    private String phone;
    @Column(name = "national_id_ref", length = 100)
    private String nationalIdRef;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "village_id")
    private Village village;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private BeneficiaryStatus status = BeneficiaryStatus.ACTIVE;
    @Enumerated(EnumType.STRING)
    @Column(name = "vulnerability_category", length = 40)
    private VulnerabilityCategory vulnerabilityCategory;
    @Column(name = "vulnerability_notes", columnDefinition = "TEXT")
    private String vulnerabilityNotes;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "merged_into_id")
    private Beneficiary mergedInto;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @Version
    @Column(nullable = false)
    private long version;

    protected Beneficiary() {
    }

    public Beneficiary(Organization organization, String fullName) {
        this.organization = organization;
        this.fullName = fullName;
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
            status = BeneficiaryStatus.ACTIVE;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Organization getOrganization() { return organization; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }
    public Integer getAgeYears() { return ageYears; }
    public void setAgeYears(Integer ageYears) { this.ageYears = ageYears; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getNationalIdRef() { return nationalIdRef; }
    public void setNationalIdRef(String nationalIdRef) { this.nationalIdRef = nationalIdRef; }
    public Village getVillage() { return village; }
    public void setVillage(Village village) { this.village = village; }
    public BeneficiaryStatus getStatus() { return status; }
    public void setStatus(BeneficiaryStatus status) { this.status = status; }
    public VulnerabilityCategory getVulnerabilityCategory() { return vulnerabilityCategory; }
    public void setVulnerabilityCategory(VulnerabilityCategory vulnerabilityCategory) { this.vulnerabilityCategory = vulnerabilityCategory; }
    public String getVulnerabilityNotes() { return vulnerabilityNotes; }
    public void setVulnerabilityNotes(String vulnerabilityNotes) { this.vulnerabilityNotes = vulnerabilityNotes; }
    public Beneficiary getMergedInto() { return mergedInto; }
    public void setMergedInto(Beneficiary mergedInto) { this.mergedInto = mergedInto; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}
