// DTO CreateAssumptionRequest du module M2.
package com.ong.se.logframe.api.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateAssumptionRequest(
		@NotBlank @Size(max = 5000) String description,
		String assumptionType,
		@Size(max = 20) String likelihood,
		@Size(max = 20) String impact,
		@Size(max = 5000) String monitoringPlan) {
}
