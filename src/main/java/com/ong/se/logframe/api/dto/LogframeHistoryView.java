// DTO LogframeHistoryView du module M2.
package com.ong.se.logframe.api.dto;

import java.time.Instant;
import java.util.UUID;

public record LogframeHistoryView(UUID id, UUID logframeId, UUID resultId, String action,
		String statusFrom, String statusTo, UUID actorId, String comment, Instant occurredAt) {
}
