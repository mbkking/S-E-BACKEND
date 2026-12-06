// DTO CreateResultRequest du module M2.
package com.ong.se.logframe.api.dto;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateResultRequest(
		@NotBlank String level,
		@Size(max = 50) String code,
		@NotBlank @Size(max = 500) String title,
		@Size(max = 5000) String description,
		UUID parentResultId,
		Integer sortOrder,
		UUID managerId,
		LocalDate startDate,
		LocalDate endDate,
		String status,
		@Size(max = 5000) String verificationSources,
		Set<UUID> indicatorIds,
		Set<UUID> activityIds,
		Set<UUID> riskIds,
		Set<UUID> objectiveIds) {
}
