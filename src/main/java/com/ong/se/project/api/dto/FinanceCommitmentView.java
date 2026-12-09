// DTO applicatif chaine financiere : engagement lie a une ligne (B33).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record FinanceCommitmentView(
		UUID id,
		UUID projectId,
		String reference,
		String supplier,
		String description,
		UUID lineId,
		UUID activityId,
		BigDecimal amount,
		String date,
		String status,
		long revision,
		List<FinanceEventView> history) {}
