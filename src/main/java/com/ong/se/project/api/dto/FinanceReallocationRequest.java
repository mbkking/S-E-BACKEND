// DTO applicatif chaine financiere : reallocation de budget entre lignes (B35).
package com.ong.se.project.api.dto;

import java.math.BigDecimal;

public record FinanceReallocationRequest(String fromLineId, String toLineId, BigDecimal amount, String reason) {}
