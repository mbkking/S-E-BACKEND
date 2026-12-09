// DTO d'une source de financement d'un projet (B25).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record ProjectFundingView(
		UUID id,
		UUID donorId,
		String donorName,
		String label,
		BigDecimal amount,
		String currency,
		LocalDate startDate,
		LocalDate endDate
) {
}
