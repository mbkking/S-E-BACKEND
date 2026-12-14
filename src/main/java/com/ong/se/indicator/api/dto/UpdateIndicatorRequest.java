// DTO UpdateIndicatorRequest du module M3.
package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.Size;

public record UpdateIndicatorRequest(
		@Size(max = 50) String code,
		@Size(max = 255) String title,
		@Size(max = 5000) String definition,
		@Size(max = 30) String type,
		@Size(max = 30) String level,
		@Size(max = 50) String unit,
		BigDecimal baseline,
		LocalDate baselineDate,
		@Size(max = 30) String frequency,
		@Size(max = 20) String direction,
		@Size(max = 50) String calculationMethod,
		@Size(max = 255) String source,
		@Size(max = 500) String meansOfVerification,
		UUID managerId,
		@Size(max = 20) String status,
		Boolean active,
		@Size(max = 30) String dataSource,
		UUID sourceActivityId,
		@Size(max = 100) String sourceInterventionType) {
}
