// DTO LogframeListItem du module M2.
package com.ong.se.logframe.api.dto;

import java.time.Instant;
import java.util.UUID;

public record LogframeListItem(UUID id, UUID projectId, int versionNumber, String status, String title,
		Instant createdAt, Instant submittedAt, Instant validatedAt, Instant publishedAt) {
}
