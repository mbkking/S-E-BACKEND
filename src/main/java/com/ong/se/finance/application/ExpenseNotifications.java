// Notifications du circuit des depenses : prevenir ceux qui ont l'etape suivante.
package com.ong.se.finance.application;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.ong.se.finance.domain.Expense;
import com.ong.se.finance.domain.Expense.Status;
import com.ong.se.notification.application.NotificationRecipients;
import com.ong.se.notification.application.NotificationRecipients.Grants;
import com.ong.se.notification.application.WorkflowNotification;

/**
 * Apres chaque etape, les regles du circuit ({@link ExpenseRules}) sont rejouees pour chaque
 * personne du perimetre : celles qui ont maintenant une action a faire sont prevenues. Le
 * demandeur est prevenu quand sa demande est rejetee, validee, payee ou soldee.
 */
@Component
class ExpenseNotifications {

	/** Actions qui ne sont pas « l'etape suivante » du circuit. */
	private static final Set<String> NOT_NEXT_STEP = Set.of("update", "cancel", "reject");

	private static final Map<Status, String> STEP_LABELS = Map.ofEntries(
			Map.entry(Status.DRAFT, "à corriger puis soumettre"),
			Map.entry(Status.SUBMITTED, "à imputer"),
			Map.entry(Status.IMPUTED, "à contrôler ou valider"),
			Map.entry(Status.CHECKED, "bon de commande ou validation"),
			Map.entry(Status.COMMITTED, "à viser ou valider"),
			Map.entry(Status.ENDORSED, "à valider"),
			Map.entry(Status.VALIDATED, "à décaisser ou réceptionner"),
			Map.entry(Status.DELIVERED, "facture à enregistrer"),
			Map.entry(Status.LIQUIDATED, "paiement à ordonnancer"),
			Map.entry(Status.PAYMENT_ORDERED, "à payer"),
			Map.entry(Status.DISBURSED, "à justifier"),
			Map.entry(Status.JUSTIFIED, "justification à contrôler"),
			Map.entry(Status.CHECKED_JUSTIFICATION, "avance à solder"));

	private final NotificationRecipients recipients;
	private final ApplicationEventPublisher events;

	ExpenseNotifications(NotificationRecipients recipients, ApplicationEventPublisher events) {
		this.recipients = recipients;
		this.events = events;
	}

	/** A appeler apres l'enregistrement de l'etape, dans la meme transaction. */
	void afterStep(UUID actorId, Expense expense, String action, ExpenseRules.Facts facts, String comment) {
		notifyNextActors(actorId, expense, facts);
		notifyRequester(actorId, expense, action, comment);
	}

	private void notifyNextActors(UUID actorId, Expense expense, ExpenseRules.Facts facts) {
		String step = STEP_LABELS.get(expense.getStatus());
		if (step == null) {
			return;
		}
		Set<UUID> next = new LinkedHashSet<>();
		Map<UUID, Grants> grants = recipients.grantsOnProject(expense.getOrganizationId(), expense.getProjectId());
		grants.forEach((userId, grant) -> {
			ExpenseRules.Actor actor = new ExpenseRules.Actor(userId, grant.permissions(), grant.roles());
			List<String> actions = ExpenseRules.available(actor, expense, facts);
			if (actions.stream().anyMatch(code -> !NOT_NEXT_STEP.contains(code))) {
				next.add(userId);
			}
		});
		// Le demandeur est prevenu a part, avec le motif, quand sa demande lui revient.
		if (expense.getStatus() == Status.DRAFT || expense.getStatus() == Status.DISBURSED) {
			next.remove(expense.getRequestedBy());
		}
		publish(next, actorId, expense, "EXPENSE_ACTION_REQUIRED",
				"Dépense " + expense.getReference() + " : " + step, summary(expense));
	}

	private void notifyRequester(UUID actorId, Expense expense, String action, String comment) {
		String title = switch (action) {
			case "REJECTED" -> "Votre dépense " + expense.getReference() + " a été rejetée";
			case "JUSTIFICATION_REJECTED" -> "Justification de " + expense.getReference() + " à reprendre";
			case "VALIDATED" -> "Votre dépense " + expense.getReference() + " est validée";
			case "PAID" -> "Votre dépense " + expense.getReference() + " est payée";
			case "DISBURSED" -> "Fonds décaissés pour " + expense.getReference() + " : à justifier";
			case "SETTLED", "JUSTIFICATION_CHECKED" -> "Dépense " + expense.getReference() + " soldée";
			default -> null;
		};
		if (title == null) {
			return;
		}
		String body = comment == null || comment.isBlank() ? summary(expense) : "Motif : " + comment;
		publish(Set.of(expense.getRequestedBy()), actorId, expense, "EXPENSE_" + action, title, body);
	}

	private void publish(Set<UUID> to, UUID actorId, Expense expense, String type, String title, String body) {
		if (to.isEmpty()) {
			return;
		}
		events.publishEvent(new WorkflowNotification(
				expense.getOrganizationId(),
				to,
				actorId,
				type,
				title,
				body,
				"/tenant-workspace/modules/M11/depenses/" + expense.getId(),
				"Expense",
				expense.getId()));
	}

	private static String summary(Expense expense) {
		BigDecimal amount = expense.getAmount() == null ? BigDecimal.ZERO : expense.getAmount();
		NumberFormat format = NumberFormat.getIntegerInstance(Locale.FRANCE);
		return expense.getObject() + " · " + format.format(amount) + " " + expense.getCurrency();
	}
}
