package com.ong.se.project.api.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateIncidentRequest(
		@Size(max = 50) String code,
		@NotBlank @Size(max = 255) String title,
		@Size(max = 4000) String description,
		@Size(max = 30) String severity,
		@Size(max = 30) String status,
		LocalDate incidentDate,
		@Size(max = 4000) String resolution) {
}
