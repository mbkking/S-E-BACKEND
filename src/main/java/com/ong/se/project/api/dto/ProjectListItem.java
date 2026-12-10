// DTO ProjectListItem du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ProjectListItem(UUID id, String code, String name, String status, UUID donorId, String donorName,
		UUID managerId, String managerName, LocalDate startDate, LocalDate endDate, Integer beneficiariesTarget,
		String kind, UUID programId, java.util.List<UUID> sectorIds) {
}
