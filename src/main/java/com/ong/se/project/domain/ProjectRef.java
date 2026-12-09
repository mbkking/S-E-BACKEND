// Classe Java ProjectRef du backend S&E.
package com.ong.se.project.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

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
import jakarta.persistence.Version;

@Entity
@Table(name = "projects")
public class ProjectRef {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "organization_id", nullable = false)
	private Organization organization;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private ProjectKind kind = ProjectKind.PROJECT;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "program_id")
	private ProjectRef program;

	@Column(nullable = false, length = 50)
	private String code;

	@Column(nullable = false, length = 200)
	private String name;

	@Column(columnDefinition = "TEXT")
	private String description;

	@Column(name = "general_objective", columnDefinition = "TEXT")
	private String generalObjective;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "donor_id")
	private Donor donor;

	@Column(name = "budget_amount", precision = 19, scale = 2)
	private BigDecimal budgetAmount;

	@Column(length = 3)
	private String currency;

	@Column(name = "start_date")
	private LocalDate startDate;

	@Column(name = "end_date")
	private LocalDate endDate;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 30)
	private ProjectStatus status = ProjectStatus.EN_PREPARATION;

	@Column(name = "direct_households_target")
	private Integer directHouseholdsTarget;

	@Column(name = "beneficiaries_target")
	private Integer beneficiariesTarget;

	@Column(name = "progress_method", nullable = false, length = 40)
	private String progressMethod = "QUANTITY_RATIO";

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "manager_user_id")
	private User manager;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "created_by")
	private User createdBy;

	@Column(name = "started_at")
	private Instant startedAt;

	@Column(name = "submitted_at")
	private Instant submittedAt;

	@Column(name = "approved_at")
	private Instant approvedAt;

	@Column(name = "suspended_at")
	private Instant suspendedAt;

	@Column(name = "closed_at")
	private Instant closedAt;

	@Column(name = "suspension_reason", columnDefinition = "TEXT")
	private String suspensionReason;

	@Column(name = "closure_note", columnDefinition = "TEXT")
	private String closureNote;

	@Column(nullable = false)
	private boolean active = true;

	@Column(name = "deleted_at")
	private Instant deletedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "deleted_by")
	private User deletedBy;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	@Column(nullable = false)
	private long version;

	protected ProjectRef() {
	}

	public ProjectRef(Organization organization, String code, String name) {
		this.organization = organization;
		this.code = code;
		this.name = name;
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
			status = ProjectStatus.EN_PREPARATION;
		}
	}

	@PreUpdate
	void preUpdate() {
		updatedAt = Instant.now();
	}

	public UUID getId() { return id; }
	public Organization getOrganization() { return organization; }
	public void setOrganization(Organization organization) { this.organization = organization; }
	public ProjectKind getKind() { return kind; }
	public void setKind(ProjectKind kind) { this.kind = kind; }
	public ProjectRef getProgram() { return program; }
	public void setProgram(ProjectRef program) { this.program = program; }
	public String getCode() { return code; }
	public void setCode(String code) { this.code = code; }
	public String getName() { return name; }
	public void setName(String name) { this.name = name; }
	public String getDescription() { return description; }
	public void setDescription(String description) { this.description = description; }
	public String getGeneralObjective() { return generalObjective; }
	public void setGeneralObjective(String generalObjective) { this.generalObjective = generalObjective; }
	public Donor getDonor() { return donor; }
	public void setDonor(Donor donor) { this.donor = donor; }
	public BigDecimal getBudgetAmount() { return budgetAmount; }
	public void setBudgetAmount(BigDecimal budgetAmount) { this.budgetAmount = budgetAmount; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { this.currency = currency; }
	public LocalDate getStartDate() { return startDate; }
	public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
	public LocalDate getEndDate() { return endDate; }
	public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
	public ProjectStatus getStatus() { return status; }
	public void setStatus(ProjectStatus status) { this.status = status; }
	public Integer getDirectHouseholdsTarget() { return directHouseholdsTarget; }
	public void setDirectHouseholdsTarget(Integer directHouseholdsTarget) { this.directHouseholdsTarget = directHouseholdsTarget; }
	public Integer getBeneficiariesTarget() { return beneficiariesTarget; }
	public void setBeneficiariesTarget(Integer beneficiariesTarget) { this.beneficiariesTarget = beneficiariesTarget; }

	public String getProgressMethod() { return progressMethod; }
	public void setProgressMethod(String progressMethod) { this.progressMethod = progressMethod; }
	public User getManager() { return manager; }
	public void setManager(User manager) { this.manager = manager; }
	public User getCreatedBy() { return createdBy; }
	public void setCreatedBy(User createdBy) { this.createdBy = createdBy; }
	public Instant getStartedAt() { return startedAt; }
	public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }
	public Instant getSubmittedAt() { return submittedAt; }
	public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
	public Instant getApprovedAt() { return approvedAt; }
	public void setApprovedAt(Instant approvedAt) { this.approvedAt = approvedAt; }
	public Instant getSuspendedAt() { return suspendedAt; }
	public void setSuspendedAt(Instant suspendedAt) { this.suspendedAt = suspendedAt; }
	public Instant getClosedAt() { return closedAt; }
	public void setClosedAt(Instant closedAt) { this.closedAt = closedAt; }
	public String getSuspensionReason() { return suspensionReason; }
	public void setSuspensionReason(String suspensionReason) { this.suspensionReason = suspensionReason; }
	public String getClosureNote() { return closureNote; }
	public void setClosureNote(String closureNote) { this.closureNote = closureNote; }
	public boolean isActive() { return active; }
	public void setActive(boolean active) { this.active = active; }
	public Instant getDeletedAt() { return deletedAt; }
	public void setDeletedAt(Instant deletedAt) { this.deletedAt = deletedAt; }
	public User getDeletedBy() { return deletedBy; }
	public void setDeletedBy(User deletedBy) { this.deletedBy = deletedBy; }
	public Instant getCreatedAt() { return createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public long getVersion() { return version; }
}
