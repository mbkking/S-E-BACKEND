// DTO applicatif chaine financiere : creation / mise a jour de convention (B31).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.util.List;

public record FinanceConventionRequest(
		String referenceId,
		String agreementRef,
		BigDecimal amount,
		String currency,
		String startDate,
		String endDate,
		List<FinanceTrancheRequest> tranches) {}
