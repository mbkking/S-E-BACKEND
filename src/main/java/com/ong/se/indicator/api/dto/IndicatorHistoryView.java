// DTO IndicatorHistoryView du module M3.
package com.ong.se.indicator.api.dto;

import java.time.Instant;
import java.util.UUID;

public record IndicatorHistoryView(
		UUID id,
		UUID indicatorId,
		UUID realisationId,
		UUID targetId,
		String action,
		UUID actorId,
		String actorName,
		String details,
		Instant occurredAt) {
}
