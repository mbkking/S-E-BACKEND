// Notifications du circuit de validation des mesures d'indicateur.
package com.ong.se.indicator.application;

import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.ong.se.indicator.domain.Indicator;
import com.ong.se.indicator.domain.IndicatorRealisation;
import com.ong.se.notification.application.NotificationRecipients;
import com.ong.se.notification.application.WorkflowNotification;

/**
 * Mesure soumise ou renvoyée : ceux qui peuvent la valider sur le projet. Validée ou rejetée :
 * celui qui l'a saisie, avec le motif du rejet. L'auteur de l'action n'est jamais notifié.
 */
@Component
class IndicatorNotifications {

	private final NotificationRecipients recipients;
	private final ApplicationEventPublisher events;

	IndicatorNotifications(NotificationRecipients recipients, ApplicationEventPublisher events) {
		this.recipients = recipients;
		this.events = events;
	}

	void submitted(IndicatorRealisation realisation, UUID actorId, boolean resubmitted) {
		Indicator indicator = realisation.getIndicator();
		UUID org = indicator.getProject().getOrganization().getId();
		Set<UUID> to = recipients.withPermission(org, "indicator:validate_realisation",
				indicator.getProject().getId());
		publish(realisation, actorId, to, resubmitted ? "INDICATOR_REALISATION_RESUBMITTED"
				: "INDICATOR_REALISATION_SUBMITTED",
				"Mesure à valider : " + indicator.getCode() + (resubmitted ? " (corrigée)" : ""),
				value(realisation) + " · " + realisation.getPeriodStart() + " → " + realisation.getPeriodEnd());
	}

	void validated(IndicatorRealisation realisation, UUID actorId) {
		toSubmitter(realisation, actorId, "INDICATOR_REALISATION_VALIDATED",
				"Mesure validée : " + realisation.getIndicator().getCode(),
				value(realisation) + " compte maintenant dans l'indicateur.");
	}

	void rejected(IndicatorRealisation realisation, UUID actorId, String reason) {
		toSubmitter(realisation, actorId, "INDICATOR_REALISATION_REJECTED",
				"Mesure rejetée : " + realisation.getIndicator().getCode(),
				reason == null || reason.isBlank() ? "À corriger." : "Motif : " + reason);
	}

	private void toSubmitter(IndicatorRealisation realisation, UUID actorId, String type, String title,
			String body) {
		if (realisation.getSubmittedBy() == null) {
			return;
		}
		publish(realisation, actorId, Set.of(realisation.getSubmittedBy().getId()), type, title, body);
	}

	private void publish(IndicatorRealisation realisation, UUID actorId, Set<UUID> to, String type, String title,
			String body) {
		if (to.isEmpty()) {
			return;
		}
		Indicator indicator = realisation.getIndicator();
		events.publishEvent(new WorkflowNotification(indicator.getProject().getOrganization().getId(), to, actorId,
				type, title, body, "/tenant-workspace/modules/M03/" + indicator.getId(), "IndicatorRealisation",
				realisation.getId()));
	}

	private static String value(IndicatorRealisation realisation) {
		if (realisation.getTextValue() != null && realisation.getValue() == null) {
			return "Mesure qualitative";
		}
		String unit = realisation.getIndicator().getUnit();
		return (realisation.getValue() == null ? "—" : realisation.getValue().stripTrailingZeros().toPlainString())
				+ (unit == null || unit.isBlank() ? "" : " " + unit);
	}
}
