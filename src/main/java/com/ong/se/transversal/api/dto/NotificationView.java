package com.ong.se.transversal.api.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationView(
		UUID id,
		String type,
		String title,
		String body,
		String resourceType,
		UUID resourceId,
		Instant readAt,
		Instant createdAt) {
}
