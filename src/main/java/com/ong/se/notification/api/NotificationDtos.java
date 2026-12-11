// DTO de la boite de reception des notifications.
package com.ong.se.notification.api;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class NotificationDtos {

	private NotificationDtos() {
	}

	public record NotificationView(
			UUID id,
			String type,
			String title,
			String body,
			String link,
			String entityType,
			UUID entityId,
			String actorName,
			Instant createdAt,
			Instant readAt) {
	}

	public record Inbox(long unreadCount, List<NotificationView> items) {
	}

	public record UnreadCount(long unreadCount) {
	}
}
