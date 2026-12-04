// DTO applicatif budget (A2.10 MVP).
package com.ong.se.project.api.dto;
import java.math.BigDecimal; import java.time.Instant; import java.util.UUID;
public record BudgetLineView(UUID id, UUID projectId, String code, String label, BigDecimal plannedAmount, BigDecimal committedAmount, BigDecimal actualAmount, String currency, String periodLabel, Instant createdAt, Instant updatedAt) {}
