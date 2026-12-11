package com.ong.se.transversal.application;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.project.infrastructure.ProjectActivityRepository;
import com.ong.se.project.infrastructure.ProjectIncidentRepository;
import com.ong.se.transversal.infrastructure.NotificationRepository;

@Component
public class DueReminderScheduler {

	private final ProjectIncidentRepository incidentRepository;
	private final ProjectActivityRepository activityRepository;
	private final NotificationInboxService notificationInboxService;
	private final NotificationRepository notificationRepository;

	public DueReminderScheduler(ProjectIncidentRepository incidentRepository,
			ProjectActivityRepository activityRepository,
			NotificationInboxService notificationInboxService,
			NotificationRepository notificationRepository) {
		this.incidentRepository = incidentRepository;
		this.activityRepository = activityRepository;
		this.notificationInboxService = notificationInboxService;
		this.notificationRepository = notificationRepository;
	}

	@Scheduled(cron = "0 0 6 * * *")
	@Transactional
	public void remindDueItems() {
		LocalDate today = LocalDate.now(ZoneOffset.UTC);
		LocalDate limit = today.plusDays(3);

		incidentRepository.findAll().stream()
				.filter(i -> i.getDueDate() != null)
				.filter(i -> !i.getDueDate().isBefore(today) && !i.getDueDate().isAfter(limit))
				.filter(i -> !"CLOSED".equalsIgnoreCase(i.getStatus()) && !"RESOLVED".equalsIgnoreCase(i.getStatus()))
				.filter(i -> i.getOwnerUserId() != null)
				.forEach(i -> {
					if (!alreadyNotified(i.getOwnerUserId(), "DUE_SOON_INCIDENT", i.getId())) {
						notificationInboxService.publishToUser(i.getOwnerUserId(), "DUE_SOON_INCIDENT",
								"Echeance proche (incident)",
								"L'incident '" + i.getTitle() + "' arrive ? ?ch?ance le " + i.getDueDate() + ".",
								"PROJECT_INCIDENT", i.getId());
					}
				});

		activityRepository.findAll().stream()
				.filter(a -> a.getEndDate() != null)
				.filter(a -> !a.getEndDate().isBefore(today) && !a.getEndDate().isAfter(limit))
				.filter(a -> a.getStatus() == null || (!"DONE".equalsIgnoreCase(a.getStatus()) && !"COMPLETED".equalsIgnoreCase(a.getStatus()) && !"CANCELLED".equalsIgnoreCase(a.getStatus())))
				.filter(a -> a.getResponsible() != null && a.getResponsible().getId() != null)
				.forEach(a -> {
					if (!alreadyNotified(a.getResponsible().getId(), "DUE_SOON_ACTIVITY", a.getId())) {
						notificationInboxService.publishToUser(a.getResponsible().getId(), "DUE_SOON_ACTIVITY",
								"Echeance proche (activit?)",
								"L'activit? '" + a.getName() + "' arrive ? ?ch?ance le " + a.getEndDate() + ".",
								"ACTIVITY", a.getId());
					}
				});
	}

	private boolean alreadyNotified(java.util.UUID recipientUserId, String type, java.util.UUID resourceId) {
		Instant since = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
		return notificationRepository.existsByRecipientUserIdAndTypeAndResourceIdAndCreatedAtAfter(recipientUserId, type, resourceId, since);
	}
}
