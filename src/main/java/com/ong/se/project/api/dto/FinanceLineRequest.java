// DTO applicatif chaine financiere : creation / mise a jour de ligne budgetaire enrichie (B32-B36).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;

public record FinanceLineRequest(
		String code,
		String label,
		String category,
		String structureId,
		String funderId,
		String currency,
		BigDecimal amount,
		String reason) {}
