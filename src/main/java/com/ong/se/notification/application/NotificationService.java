package com.ong.se.notification.application;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Consomme les notifications de workflow (projets, depenses, etc.) et les ecrit
 * dans la table notifications (inbox principale). L'ecriture a lieu apres commit
 * de la transaction metier ; l'auteur de l'action n'est pas notifie.
 */
@Service
public class NotificationService {

	private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);

	private final JdbcTemplate jdbc;

	public NotificationService(JdbcTemplate jdbc) {
		this.jdbc = jdbc;
	}

	@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	public void onWorkflow(WorkflowNotification notification) {
		try {
			for (UUID recipient : notification.recipients()) {
				if (recipient == null || recipient.equals(notification.actorId())) {
					continue;
				}
				insert(notification, recipient);
			}
		} catch (RuntimeException error) {
			LOG.warn("Notification {} non enregistree : {}", notification.type(), error.getMessage());
		}
	}

	private void insert(WorkflowNotification notification, UUID recipient) {
		jdbc.update("""
				insert into notifications (id, organization_id, recipient_user_id, type, title, body, resource_type, resource_id, created_at)
				values (?, ?, ?, ?, ?, ?, ?, ?, now())
				""",
				UUID.randomUUID(),
				notification.organizationId(),
				recipient,
				notification.type(),
				truncate(notification.title(), 255),
				truncate(notification.body(), 4000),
				notification.entityType(),
				notification.entityId());
	}

	private static String truncate(String value, int max) {
		if (value == null) return null;
		return value.length() <= max ? value : value.substring(0, max - 1) + "...";
	}
}
