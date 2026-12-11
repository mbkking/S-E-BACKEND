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
		String severity,
		String status,
		LocalDate incidentDate,
		UUID reportedBy,
		Instant resolvedAt,
		String resolution,
		Instant createdAt,
		Instant updatedAt) {
}
