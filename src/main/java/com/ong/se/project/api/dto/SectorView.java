// DTO de consultation d'un secteur d'intervention (B26).
package com.ong.se.project.api.dto;

import java.time.Instant;
import java.util.UUID;

public record SectorView(
		UUID id,
		String code,
		String name,
		String description,
		boolean active,
		Instant createdAt,
		Instant updatedAt,
		long version
) {
}
