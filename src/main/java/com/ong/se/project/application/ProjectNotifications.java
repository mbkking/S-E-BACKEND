// Notifications du cycle de vie d'un projet.
package com.ong.se.project.application;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.ong.se.notification.application.NotificationRecipients;
import com.ong.se.notification.application.WorkflowNotification;
import com.ong.se.project.domain.ProjectKind;
import com.ong.se.project.domain.ProjectRef;

/**
 * Soumis : ceux qui peuvent approuver. Approuve : ceux qui peuvent demarrer, plus le
 * createur et le chef de projet. Renvoye, rejete, suspendu, repris, clos : le createur
 * et le chef de projet, avec le motif.
 */
@Component
class ProjectNotifications {

	private final NotificationRecipients recipients;
	private final ApplicationEventPublisher events;

	ProjectNotifications(NotificationRecipients recipients, ApplicationEventPublisher events) {
		this.recipients = recipients;
		this.events = events;
	}

	void afterTransition(ProjectRef project, UUID actorId, String action, String comment) {
		UUID org = project.getOrganization().getId();
		String label = label(project);
		switch (action) {
			case "PROJECT_SUBMITTED" -> publish(project, actorId,
					recipients.withPermission(org, "project:approve", project.getId()),
					action, label + " soumis : en attente de votre approbation", null);
			case "PROJECT_APPROVED" -> {
				Set<UUID> to = owners(project);
				to.addAll(recipients.withPermission(org, "project:start", project.getId()));
				publish(project, actorId, to, action, label + " approuvé : il peut être démarré", comment);
			}
			case "PROJECT_RETURNED" -> publish(project, actorId, owners(project), action,
					label + " renvoyé pour correction", comment);
			case "PROJECT_REJECTED" -> publish(project, actorId, owners(project), action,
					label + " rejeté", comment);
			case "PROJECT_SUSPENDED" -> publish(project, actorId, owners(project), action,
					label + " suspendu", comment);
			case "PROJECT_RESUMED" -> publish(project, actorId, owners(project), action,
					label + " repris", comment);
			case "PROJECT_CLOSED" -> publish(project, actorId, owners(project), action,
					label + " clôturé", comment);
			default -> {
				// Demarrage : le chef de projet est lui-meme l'auteur, rien a signaler.
			}
		}
	}

	/** Createur et chef de projet. */
	private static Set<UUID> owners(ProjectRef project) {
		Set<UUID> owners = new LinkedHashSet<>();
		if (project.getCreatedBy() != null) {
			owners.add(project.getCreatedBy().getId());
		}
		if (project.getManager() != null) {
			owners.add(project.getManager().getId());
		}
		return owners;
	}

	private void publish(ProjectRef project, UUID actorId, Set<UUID> to, String type, String title, String comment) {
		if (to.isEmpty()) {
			return;
		}
		String body = comment == null || comment.isBlank() ? project.getName() : "Motif : " + comment;
		String segment = project.getKind() == ProjectKind.PROGRAM ? "programmes" : "projets";
		events.publishEvent(new WorkflowNotification(
				project.getOrganization().getId(),
				to,
				actorId,
				type,
				title,
				body,
				"/tenant-workspace/modules/M01/" + segment + "/" + project.getId(),
				"Project",
				project.getId()));
	}

	private static String label(ProjectRef project) {
		String kind = project.getKind() == ProjectKind.PROGRAM ? "Programme " : "Projet ";
		return kind + (project.getCode() == null ? project.getName() : project.getCode());
	}
}
