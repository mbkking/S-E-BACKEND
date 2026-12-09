// DTO UpdateProjectRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonIgnore;

public class UpdateProjectRequest {
	private String code;
	private String name;
	private String description;
	private String generalObjective;
	private UUID donorId;
	private BigDecimal budget;
	private String currency;
	private LocalDate startDate;
	private LocalDate endDate;
	private Integer directHouseholdsTarget;
	private Integer beneficiariesTarget;
	private UUID managerId;
	private String kind;
	private UUID programId;
	private List<UUID> sectorIds;
	private List<ProjectFundingInput> fundings;
	@JsonIgnore
	private final Set<String> provided = new HashSet<>();
	@JsonIgnore
	private final Set<String> unknown = new HashSet<>();

	@JsonAnySetter
	public void anySetter(String name, Object value) { unknown.add(name); }

	public String getCode() { return code; }
	public void setCode(String code) { provided.add("code"); this.code = code; }
	public String getName() { return name; }
	public void setName(String name) { provided.add("name"); this.name = name; }
	public String getDescription() { return description; }
	public void setDescription(String description) { provided.add("description"); this.description = description; }
	public String getGeneralObjective() { return generalObjective; }
	public void setGeneralObjective(String generalObjective) { provided.add("generalObjective"); this.generalObjective = generalObjective; }
	public UUID getDonorId() { return donorId; }
	public void setDonorId(UUID donorId) { provided.add("donorId"); this.donorId = donorId; }
	public BigDecimal getBudget() { return budget; }
	public void setBudget(BigDecimal budget) { provided.add("budget"); this.budget = budget; }
	public String getCurrency() { return currency; }
	public void setCurrency(String currency) { provided.add("currency"); this.currency = currency; }
	public LocalDate getStartDate() { return startDate; }
	public void setStartDate(LocalDate startDate) { provided.add("startDate"); this.startDate = startDate; }
	public LocalDate getEndDate() { return endDate; }
	public void setEndDate(LocalDate endDate) { provided.add("endDate"); this.endDate = endDate; }
	public Integer getDirectHouseholdsTarget() { return directHouseholdsTarget; }
	public void setDirectHouseholdsTarget(Integer directHouseholdsTarget) { provided.add("directHouseholdsTarget"); this.directHouseholdsTarget = directHouseholdsTarget; }
	public Integer getBeneficiariesTarget() { return beneficiariesTarget; }
	public void setBeneficiariesTarget(Integer beneficiariesTarget) { provided.add("beneficiariesTarget"); this.beneficiariesTarget = beneficiariesTarget; }
	public UUID getManagerId() { return managerId; }
	public void setManagerId(UUID managerId) { provided.add("managerId"); this.managerId = managerId; }
	public String getKind() { return kind; }
	public void setKind(String kind) { provided.add("kind"); this.kind = kind; }
	public UUID getProgramId() { return programId; }
	public void setProgramId(UUID programId) { provided.add("programId"); this.programId = programId; }
	public List<UUID> getSectorIds() { return sectorIds; }
	public void setSectorIds(List<UUID> sectorIds) { provided.add("sectorIds"); this.sectorIds = sectorIds; }
	public List<ProjectFundingInput> getFundings() { return fundings; }
	public void setFundings(List<ProjectFundingInput> fundings) { provided.add("fundings"); this.fundings = fundings; }
	public Set<String> getProvided() { return provided; }
	public Set<String> getUnknown() { return unknown; }
}
