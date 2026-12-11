// Notification a envoyer apres validation de la transaction qui l'a provoquee.
package com.ong.se.notification.application;

import java.util.Set;
import java.util.UUID;

/**
 * Publiee pendant une transaction metier ; ecrite seulement si cette transaction est
 * validee (voir {@link NotificationService#onWorkflow}).
 *
 * @param recipients destinataires deja resolus ; l'auteur de l'action en est retire
 * @param link       chemin du front, sans domaine (ex. /tenant-workspace/modules/M11/...)
 */
public record WorkflowNotification(
		UUID organizationId,
		Set<UUID> recipients,
		UUID actorId,
		String type,
		String title,
		String body,
		String link,
		String entityType,
		UUID entityId) {
}
