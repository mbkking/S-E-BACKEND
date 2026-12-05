// DTO de consultation d'un bailleur.
package com.ong.se.project.api.dto;

import java.time.Instant;
import java.util.UUID;

public record DonorView(
		UUID id,
		String code,
		String name,
		String type,
		String country,
		String address,
		String contactName,
		String contactEmail,
		String contactPhone,
		String website,
		String institutionalInfo,
		boolean active,
		Instant archivedAt,
		String archiveReason,
		long projectCount,
		long activeProjectCount,
		Instant createdAt,
		Instant updatedAt,
		long version
) {
}
