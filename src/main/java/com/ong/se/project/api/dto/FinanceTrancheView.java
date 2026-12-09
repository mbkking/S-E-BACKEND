// DTO applicatif chaine financiere : tranches de convention (B31).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;

public record FinanceTrancheView(String id, String label, String expectedDate, BigDecimal amount, String receivedDate) {
	public BigDecimal value() {
		return amount == null ? BigDecimal.ZERO : amount;
	}
}
