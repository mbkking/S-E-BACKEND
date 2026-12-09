// DTO applicatif chaine financiere : creation / mise a jour d'engagement (B33).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;

public record FinanceCommitmentRequest(
		String reference,
		String supplier,
		String description,
		String lineId,
		String activityId,
		BigDecimal amount,
		String date) {}
