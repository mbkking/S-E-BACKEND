// DTO applicatif chaine financiere : creation / mise a jour de depense justifiee (B34).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;

public record FinanceExpenseRequest(
		String reference,
		String date,
		String payee,
		String description,
		String lineId,
		String activityId,
		String commitmentId,
		BigDecimal amount,
		String evidenceUrl,
		String overrunReason) {}
