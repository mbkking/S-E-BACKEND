// Entite JPA BeneficiaryProject du module M8 : inscription d un beneficiaire a un projet.
package com.ong.se.beneficiary.domain;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.ong.se.identity.domain.User;
import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectZone;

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
@Table(name = "beneficiary_projects")
public class BeneficiaryProject {
    @Id
    private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "beneficiary_id", nullable = false)
    private Beneficiary beneficiary;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private ProjectRef project;
    @Enumerated(EnumType.STRING)
    @Column(name = "direct_indirect", nullable = false, length = 20)
    private DirectIndirect directIndirect;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EnrollmentStatus status = EnrollmentStatus.ACTIVE;
    @Enumerated(EnumType.STRING)
    @Column(name = "beneficiary_type", length = 40)
    private BeneficiaryType beneficiaryType;
    @Column(length = 60)
    private String category;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id")
    private ProjectZone zone;
    @Column(name = "exit_date")
    private LocalDate exitDate;
    @Column(columnDefinition = "TEXT")
    private String notes;
    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private User createdBy;

    protected BeneficiaryProject() {
    }

    public BeneficiaryProject(Beneficiary beneficiary, ProjectRef project, DirectIndirect directIndirect) {
        this.beneficiary = beneficiary;
        this.project = project;
        this.directIndirect = directIndirect;
    }

    @PrePersist
    void prePersist() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        Instant now = Instant.now();
        if (registeredAt == null) {
            registeredAt = now;
        }
        if (updatedAt == null) {
            updatedAt = registeredAt;
        }
        if (status == null) {
            status = EnrollmentStatus.ACTIVE;
        }
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public Beneficiary getBeneficiary() { return beneficiary; }
    public void setBeneficiary(Beneficiary beneficiary) { this.beneficiary = beneficiary; }
    public ProjectRef getProject() { return project; }
    public DirectIndirect getDirectIndirect() { return directIndirect; }
    public void setDirectIndirect(DirectIndirect directIndirect) { this.directIndirect = directIndirect; }
    public EnrollmentStatus getStatus() { return status; }
    public void setStatus(EnrollmentStatus status) { this.status = status; }
    public BeneficiaryType getBeneficiaryType() { return beneficiaryType; }
    public void setBeneficiaryType(BeneficiaryType beneficiaryType) { this.beneficiaryType = beneficiaryType; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public ProjectZone getZone() { return zone; }
    public void setZone(ProjectZone zone) { this.zone = zone; }
    public LocalDate getExitDate() { return exitDate; }
    public void setExitDate(LocalDate exitDate) { this.exitDate = exitDate; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(Instant registeredAt) { this.registeredAt = registeredAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public User getCreatedBy() { return createdBy; }
    public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
}
