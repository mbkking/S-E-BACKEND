package com.ong.se.project.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record IncidentView(
		UUID id,
		UUID projectId,
		String code,
		String title,
		String description,
		String category,
		String severity,
		String status,
		String impact,
		LocalDate incidentDate,
		Instant detectedAt,
		LocalDate dueDate,
		UUID reportedBy,
		UUID ownerUserId,
		Instant resolvedAt,
		Instant closedAt,
		String resolution,
		UUID linkedRiskId,
		UUID linkedActivityId,
		UUID linkedCorrectiveActionId,
		Instant createdAt,
		Instant updatedAt) {
}
