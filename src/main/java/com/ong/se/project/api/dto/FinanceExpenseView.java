// DTO applicatif chaine financiere : depense justifiee par une piece (B34).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FinanceExpenseView(
		UUID id,
		UUID projectId,
		String reference,
		String date,
		String payee,
		String description,
		UUID lineId,
		UUID activityId,
		UUID commitmentId,
		BigDecimal amount,
		String currency,
		String evidenceUrl,
		String overrunReason,
		String status,
		String decidedBy,
		String decidedOn,
		String decisionComment,
		long revision,
		List<FinanceEventView> history) {}
