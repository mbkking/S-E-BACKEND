// DTO CreateProjectRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateProjectRequest(
		@NotBlank @Size(max = 50) String code,
		@NotBlank @Size(max = 200) String name,
		@Size(max = 5000) String description,
		@Size(max = 5000) String generalObjective,
		UUID donorId,
		@DecimalMin(value = "0.0", inclusive = true) BigDecimal budget,
		@Size(max = 3) String currency,
		LocalDate startDate,
		LocalDate endDate,
		@Min(0) Integer directHouseholdsTarget,
		@Min(0) Integer beneficiariesTarget,
		List<UUID> regionIds,
		List<@Valid ProjectZoneInput> zones,
		UUID managerId,
		List<@Valid ObjectiveInput> objectives,
		String kind,
		UUID programId,
		List<UUID> sectorIds,
		List<@Valid ProjectFundingInput> fundings
) {
	public record ObjectiveInput(@NotBlank String type, @NotBlank @Size(max = 5000) String text) {}
}
