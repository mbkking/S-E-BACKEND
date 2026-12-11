package com.ong.se.transversal.application;

import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.transversal.api.dto.NotificationView;
import com.ong.se.transversal.domain.Notification;
import com.ong.se.transversal.infrastructure.NotificationRepository;

@Service
public class NotificationInboxService {

	private final NotificationRepository notificationRepository;
	private final UserRepository userRepository;

	public NotificationInboxService(NotificationRepository notificationRepository, UserRepository userRepository) {
		this.notificationRepository = notificationRepository;
		this.userRepository = userRepository;
	}

	@Transactional(readOnly = true)
	public Page<NotificationView> list(AuthenticatedUser actor, boolean unreadOnly, int page, int size) {
		int safePage = Math.max(0, page);
		int safeSize = Math.min(Math.max(1, size), 100);
		PageRequest pageable = PageRequest.of(safePage, safeSize);
		Page<Notification> result = unreadOnly
				? notificationRepository.findByRecipientUserIdAndReadAtIsNullOrderByCreatedAtDesc(actor.userId(), pageable)
				: notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(actor.userId(), pageable);
		return result.map(this::toView);
	}

	@Transactional(readOnly = true)
	public long unreadCount(AuthenticatedUser actor) {
		return notificationRepository.countByRecipientUserIdAndReadAtIsNull(actor.userId());
	}

	@Transactional
	public NotificationView markRead(AuthenticatedUser actor, UUID notificationId) {
		Notification n = notificationRepository.findByIdAndRecipientUserId(notificationId, actor.userId())
				.orElseThrow(() -> new NotFoundException("Notification introuvable"));
		if (n.getReadAt() == null) {
			n.setReadAt(Instant.now());
			notificationRepository.save(n);
		}
		return toView(n);
	}

	@Transactional
	public int markAllRead(AuthenticatedUser actor) {
		return notificationRepository.markAllRead(actor.userId());
	}

	@Transactional
	public void publish(UUID organizationId, UUID recipientUserId, String type, String title, String body,
			String resourceType, UUID resourceId) {
		if (organizationId == null || recipientUserId == null || type == null || title == null) {
			return;
		}
		Notification n = new Notification(organizationId, recipientUserId, type, title, body, resourceType, resourceId);
		notificationRepository.save(n);
	}

	@Transactional
	public void publishToUser(UUID recipientUserId, String type, String title, String body, String resourceType,
			UUID resourceId) {
		if (recipientUserId == null) {
			return;
		}
		var user = userRepository.findById(recipientUserId).orElse(null);
		if (user == null || user.getOrganization() == null) {
			return;
		}
		publish(user.getOrganization().getId(), recipientUserId, type, title, body, resourceType, resourceId);
	}

	private NotificationView toView(Notification n) {
		return new NotificationView(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getResourceType(),
				n.getResourceId(), n.getReadAt(), n.getCreatedAt());
	}
}
