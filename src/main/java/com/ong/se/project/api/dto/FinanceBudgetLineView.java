// DTO applicatif chaine financiere : ligne budgetaire enrichie (B32-B36).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FinanceBudgetLineView(
		UUID id,
		UUID projectId,
		String code,
		String label,
		String category,
		UUID structureId,
		UUID funderId,
		String currency,
		BigDecimal amount,
		long revision,
		List<FinanceEventView> history,
		Instant createdAt,
		Instant updatedAt) {

	public static FinanceBudgetLineView of(com.ong.se.project.domain.BudgetLine line, List<FinanceEventView> history) {
		return new FinanceBudgetLineView(
				line.getId(),
				line.getProject().getId(),
				line.getCode(),
				line.getLabel(),
				line.getCategory(),
				line.getStructureId(),
				line.getConventionId(),
				line.getCurrency(),
				line.getPlannedAmount(),
				line.getRevision(),
				history,
				line.getCreatedAt(),
				line.getUpdatedAt());
	}
}
