// DTO CreateActivityRequest du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateActivityRequest(@NotNull UUID projectId, @NotNull UUID subcomponentId, @Size(max = 50) String code,
		@NotBlank @Size(max = 200) String name, @Size(max = 5000) String description, @Size(max = 30) String status,
		LocalDate startDate, LocalDate endDate, LocalDate actualStartDate, LocalDate actualEndDate, BigDecimal quantity,
		@Size(max = 50) String unit, UUID responsibleId, UUID zoneId, BigDecimal weight, List<UUID> evidenceDocumentIds,
		Boolean blocked, @Size(max = 5000) String blockedReason,
		BigDecimal plannedBudgetAmount, @Size(max = 3) String plannedBudgetCurrency) {
}
