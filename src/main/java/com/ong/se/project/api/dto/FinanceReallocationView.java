// DTO applicatif chaine financiere : reallocation de budget (B35).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record FinanceReallocationView(
		UUID id,
		UUID projectId,
		UUID fromLineId,
		UUID toLineId,
		BigDecimal amount,
		String reason,
		String createdBy,
		Instant createdAt) {}
