// DTO ProjectTeamView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.time.LocalDate;
import java.util.UUID;

public record ProjectTeamView(UUID id, UUID userId, String userEmail, String firstName, String lastName,
		String roleLabel, UUID zoneId, LocalDate startDate, LocalDate endDate, boolean active) {
}
