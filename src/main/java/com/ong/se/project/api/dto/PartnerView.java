// DTO PartnerView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.time.Instant;
import java.util.UUID;

public record PartnerView(
		UUID id,
		UUID organizationId,
		String code,
		String name,
		String type,
		String contactName,
		String contactEmail,
		String contactPhone,
		String address,
		String country,
		String website,
		String notes,
		boolean active,
		Instant archivedAt,
		String archiveReason,
		Instant createdAt,
		Instant updatedAt,
		long version
) {
}
