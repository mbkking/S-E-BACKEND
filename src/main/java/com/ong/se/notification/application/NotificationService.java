// Boite de reception des notifications de workflow.
package com.ong.se.notification.application;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.ong.se.common.error.NotFoundException;
import com.ong.se.notification.api.NotificationDtos.Inbox;
import com.ong.se.notification.api.NotificationDtos.NotificationView;

/**
 * Une notification n'est ecrite qu'une fois l'operation metier validee : si elle echoue,
 * personne n'est prevenu a tort. L'auteur de l'action n'est jamais prevenu de sa propre
 * action. Un echec d'ecriture est journalise sans annuler l'operation deja validee.
 */
@Service
public class NotificationService {

	private static final Logger LOG = LoggerFactory.getLogger(NotificationService.class);
	private static final int MAX_ITEMS = 50;

	private final NamedParameterJdbcTemplate jdbc;

	public NotificationService(JdbcTemplate jdbcTemplate) {
		this.jdbc = new NamedParameterJdbcTemplate(jdbcTemplate);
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
				insert into user_notifications (id, organization_id, recipient_id, type, title, body, link,
				    entity_type, entity_id, actor_id)
				values (:id, :org, :recipient, :type, :title, :body, :link, :entityType, :entityId, :actor)
				""", new MapSqlParameterSource()
				.addValue("id", UUID.randomUUID())
				.addValue("org", notification.organizationId())
				.addValue("recipient", recipient)
				.addValue("type", notification.type())
				.addValue("title", truncate(notification.title(), 200))
				.addValue("body", truncate(notification.body(), 500))
				.addValue("link", truncate(notification.link(), 300))
				.addValue("entityType", notification.entityType())
				.addValue("entityId", notification.entityId())
				.addValue("actor", notification.actorId()));
	}

	// Boite de reception -------------------------------------------------------------------

	@Transactional(readOnly = true)
	public Inbox inbox(UUID userId, boolean unreadOnly) {
		MapSqlParameterSource params = new MapSqlParameterSource("user", userId);
		List<NotificationView> items = jdbc.query("""
				select n.*, trim(coalesce(u.first_name, '') || ' ' || coalesce(u.last_name, '')) as actor_name
				from user_notifications n
				left join users u on u.id = n.actor_id
				where n.recipient_id = :user
				""" + (unreadOnly ? " and n.read_at is null" : "")
				+ " order by n.created_at desc limit " + MAX_ITEMS, params, (row, index) -> new NotificationView(
				row.getObject("id", UUID.class),
				row.getString("type"),
				row.getString("title"),
				row.getString("body"),
				row.getString("link"),
				row.getString("entity_type"),
				row.getObject("entity_id", UUID.class),
				blankToNull(row.getString("actor_name")),
				instant(row.getTimestamp("created_at")),
				instant(row.getTimestamp("read_at"))));
		return new Inbox(unreadCount(userId), items);
	}

	@Transactional(readOnly = true)
	public long unreadCount(UUID userId) {
		Long count = jdbc.queryForObject(
				"select count(*) from user_notifications where recipient_id = :user and read_at is null",
				new MapSqlParameterSource("user", userId), Long.class);
		return count == null ? 0 : count;
	}

	@Transactional
	public void markRead(UUID userId, UUID notificationId) {
		int updated = jdbc.update("""
				update user_notifications set read_at = coalesce(read_at, now())
				where id = :id and recipient_id = :user
				""", new MapSqlParameterSource()
				.addValue("id", notificationId)
				.addValue("user", userId));
		if (updated == 0) {
			throw new NotFoundException("Notification introuvable.");
		}
	}

	@Transactional
	public void markAllRead(UUID userId) {
		jdbc.update("update user_notifications set read_at = now() where recipient_id = :user and read_at is null",
				new MapSqlParameterSource("user", userId));
	}

	// Outils -------------------------------------------------------------------------------

	private static String truncate(String value, int max) {
		if (value == null) {
			return null;
		}
		return value.length() <= max ? value : value.substring(0, max - 1) + "…";
	}

	private static String blankToNull(String value) {
		return value == null || value.isBlank() ? null : value;
	}

	private static Instant instant(java.sql.Timestamp timestamp) {
		return timestamp == null ? null : timestamp.toInstant();
	}
}
