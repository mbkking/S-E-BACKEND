// DTO IndicatorView du module M3.
package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record IndicatorView(
		UUID id,
		UUID projectId,
		String code,
		String title,
		String definition,
		String type,
		String level,
		String unit,
		BigDecimal baseline,
		LocalDate baselineDate,
		String frequency,
		String direction,
		String calculationMethod,
		int calculationVersion,
		String source,
		String meansOfVerification,
		UUID managerId,
		String managerName,
		String status,
		boolean active,
		Instant createdAt,
		Instant updatedAt,
		long version,
		String dataSource,
		UUID sourceActivityId,
		String sourceActivityName,
		String sourceInterventionType,
		boolean automatic) {
}
