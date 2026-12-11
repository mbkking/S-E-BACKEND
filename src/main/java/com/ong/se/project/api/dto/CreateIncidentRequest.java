package com.ong.se.project.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateIncidentRequest(
		@Size(max = 50) String code,
		@NotBlank @Size(max = 255) String title,
		@Size(max = 4000) String description,
		@Size(max = 60) String category,
		@Size(max = 30) String severity,
		@Size(max = 30) String status,
		@Size(max = 30) String impact,
		LocalDate incidentDate,
		Instant detectedAt,
		LocalDate dueDate,
		UUID ownerUserId,
		@Size(max = 4000) String resolution,
		UUID linkedRiskId,
		UUID linkedActivityId,
		UUID linkedCorrectiveActionId) {
}
