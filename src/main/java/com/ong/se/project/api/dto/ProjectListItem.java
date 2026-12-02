// DTO ProjectListItem du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ProjectListItem(UUID id, String code, String name, String status, UUID donorId, UUID managerId,
		LocalDate startDate, LocalDate endDate) {}
