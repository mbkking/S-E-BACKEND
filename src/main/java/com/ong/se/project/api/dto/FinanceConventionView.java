// DTO applicatif chaine financiere : convention de financement (B31).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record FinanceConventionView(
		String id,
		UUID projectId,
		String agreementRef,
		String referenceId,
		BigDecimal amount,
		String currency,
		String startDate,
		String endDate,
		List<FinanceTrancheView> tranches,
		BigDecimal receivedAmount,
		BigDecimal expectedAmount,
		BigDecimal allocatedAmount,
		long revision,
		List<FinanceEventView> history) {

	public static FinanceConventionView of(UUID projectId, com.ong.se.project.domain.FinanceConvention convention,
			List<FinanceTrancheView> tranches, List<FinanceEventView> history) {
		BigDecimal expected = tranches.stream().map(FinanceTrancheView::value).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal received = tranches.stream()
				.filter(tranche -> tranche.receivedDate() != null && !tranche.receivedDate().isBlank())
				.map(FinanceTrancheView::value)
				.reduce(BigDecimal.ZERO, BigDecimal::add);
		return new FinanceConventionView(
				convention.getId().toString(),
				projectId,
				convention.getAgreementRef(),
				convention.getDonor() == null ? null : convention.getDonor().getId().toString(),
				convention.getAmount(),
				convention.getCurrency(),
				convention.getStartDate() == null ? null : convention.getStartDate().toString(),
				convention.getEndDate() == null ? null : convention.getEndDate().toString(),
				tranches,
				received,
				expected,
				BigDecimal.ZERO,
				convention.getVersion(),
				history);
	}
}
