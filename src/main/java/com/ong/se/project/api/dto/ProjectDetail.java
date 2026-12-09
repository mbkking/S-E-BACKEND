// DTO ProjectDetail du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record ProjectDetail(
		UUID id, String code, String name, String description, String status,
		UUID organizationId, String organizationName,
		UUID donorId, String donorName,
		BigDecimal budget, String currency,
		LocalDate startDate, LocalDate endDate,
		String generalObjective, List<ProjectObjectiveView> objectives,
		Integer directHouseholdsTarget, Integer beneficiariesTarget,
		String progressMethod,
		UUID managerId, String managerName,
		Instant startedAt, Instant submittedAt, Instant approvedAt, Instant suspendedAt, Instant closedAt,
		String suspensionReason, String closureNote, Instant createdAt, Instant updatedAt, long version,
		List<ProjectZoneView> zones, List<ProjectPartnerView> partners,
		List<ProjectStructureNodeView> structure, List<ProjectTeamView> team, List<BudgetLineView> budgetLines,
		String kind, UUID programId, List<UUID> sectorIds, List<ProjectFundingView> fundings
) {
	public record ProjectObjectiveView(UUID id, String type, String text, int sortOrder) {}
}
