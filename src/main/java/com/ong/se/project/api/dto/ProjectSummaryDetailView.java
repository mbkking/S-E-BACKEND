package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record ProjectSummaryDetailView(
		UUID projectId,
		String code,
		String name,
		String status,
		String kind,
		UUID programId,
		LocalDate startDate,
		LocalDate endDate,
		String currency,
		BigDecimal budgetPlanned,
		BigDecimal budgetCommitted,
		BigDecimal budgetSpent,
		BigDecimal budgetRemaining,
		long components,
		long activitiesTotal,
		long activitiesCompleted,
		long teamMembers,
		long risksOpen,
		long incidentsOpen,
		List<Map<String, Object>> recentActions) {
}
