package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record FinanceOverviewView(
		UUID projectId,
		String currency,
		BigDecimal planned,
		BigDecimal committed,
		BigDecimal spentValidated,
		BigDecimal spentPending,
		BigDecimal rejected,
		BigDecimal remainingToCommit,
		List<DonorSummary> byDonor) {

	public record DonorSummary(UUID donorId, String donorName, BigDecimal planned, BigDecimal committed,
			BigDecimal spentValidated) {
	}
}
