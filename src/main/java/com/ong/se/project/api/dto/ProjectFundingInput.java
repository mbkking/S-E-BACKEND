// DTO d'entree d'une source de financement d'un projet (B25).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ProjectFundingInput(
		@NotNull UUID donorId,
		@Size(max = 200) String label,
		@DecimalMin(value = "0.0", inclusive = true) BigDecimal amount,
		@Size(max = 3) String currency,
		LocalDate startDate,
		LocalDate endDate
) {
}
