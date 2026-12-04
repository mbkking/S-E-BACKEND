// DTO applicatif budget (A2.10 MVP).
package com.ong.se.project.api.dto;
import java.math.BigDecimal;
public record BudgetLineRequest(String code, String label, BigDecimal plannedAmount, BigDecimal committedAmount, BigDecimal actualAmount, String currency, String periodLabel) {}
