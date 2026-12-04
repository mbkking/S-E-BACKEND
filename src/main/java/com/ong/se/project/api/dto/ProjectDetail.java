// DTO ProjectDetail du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProjectDetail(
		UUID id, String code, String name, String description, String status,
		UUID organizationId, UUID donorId, BigDecimal budget, String currency,
		LocalDate startDate, LocalDate endDate, Integer directHouseholdsTarget,
		String progressMethod,
		UUID managerId, Instant submittedAt, Instant approvedAt, Instant suspendedAt, Instant closedAt,
		String suspensionReason, String closureNote, Instant createdAt, Instant updatedAt, long version,
		List<ProjectObjectiveView> objectives
) {
	public record ProjectObjectiveView(UUID id, String type, String text, int sortOrder) {}
}
