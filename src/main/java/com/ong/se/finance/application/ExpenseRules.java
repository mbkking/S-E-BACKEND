// Regles du circuit court de la depense : etats, droits et separation des taches (M11).
package com.ong.se.finance.application;

import static com.ong.se.finance.domain.Expense.Kind.ADVANCE;
import static com.ong.se.finance.domain.Expense.Kind.PETTY;
import static com.ong.se.finance.domain.Expense.Kind.PURCHASE_ORDER;
import static com.ong.se.finance.domain.Expense.Status.*;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ConflictException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.finance.domain.Expense;
import com.ong.se.finance.domain.Expense.Kind;
import com.ong.se.finance.domain.Expense.Status;

/**
 * Une seule source de verite pour les transitions : {@link #require} refuse une action
 * interdite, {@link #available} liste exactement les actions permises. Circuit court :
 * <ul>
 * <li>bon de commande et petite depense : demande, approbation, paiement ;</li>
 * <li>avance : demande, approbation, decaissement, justification, controle des pieces.</li>
 * </ul>
 * Regles :
 * <ul>
 * <li>R1 : rien n'est paye ni decaisse sans approbation ;</li>
 * <li>R2 : le directeur n'approuve que les demandes faites par un coordinateur ;</li>
 * <li>R3 : trois personnes distinctes : le demandeur n'approuve ni ne paie, l'approbateur ne paie pas.</li>
 * </ul>
 */
final class ExpenseRules {

	/** Ce qu'il faut savoir de l'utilisateur pour decider. */
	record Actor(UUID userId, Set<String> permissions, Set<String> roles) {

		boolean has(String permission) {
			return permissions.contains(permission);
		}
	}

	/** Faits sur la depense, fournis par le service. */
	record Facts(boolean requesterIsCoordinator) {
	}

	/** Une action : circuits concernes, etats de depart, droit requis. */
	private record Action(String code, Set<Kind> kinds, Set<Status> from, String permission) {
	}

	private static final Set<Kind> ALL = EnumSet.allOf(Kind.class);

	private static final List<Action> ACTIONS = List.of(
			new Action("update", ALL, EnumSet.of(DRAFT), "expense:request"),
			new Action("submit", ALL, EnumSet.of(DRAFT), "expense:request"),
			new Action("cancel", ALL, EnumSet.of(DRAFT), "expense:request"),
			new Action("validate", ALL, EnumSet.of(SUBMITTED), "expense:validate"),
			new Action("pay", EnumSet.of(PURCHASE_ORDER), EnumSet.of(VALIDATED), "payment:execute"),
			new Action("disburse", EnumSet.of(PETTY, ADVANCE), EnumSet.of(VALIDATED), "payment:execute"),
			new Action("justify", EnumSet.of(ADVANCE), EnumSet.of(DISBURSED), "expense:justify"),
			new Action("check-justification", EnumSet.of(ADVANCE), EnumSet.of(JUSTIFIED), "expense:impute"),
			// Avances controlees avant la simplification du circuit.
			new Action("settle", EnumSet.of(ADVANCE), EnumSet.of(CHECKED_JUSTIFICATION), "advance:settle"),
			new Action("reject", ALL, EnumSet.of(SUBMITTED, VALIDATED, JUSTIFIED), null));

	/** Droit de rejeter : celui de l'etape en attente. */
	private static final Map<Status, String> REJECT_PERMISSION = Map.of(
			SUBMITTED, "expense:validate",
			VALIDATED, "payment:execute",
			JUSTIFIED, "expense:impute");

	private ExpenseRules() {
	}

	/** Actions permises maintenant a cet utilisateur, dans l'ordre du circuit. */
	static List<String> available(Actor actor, Expense expense, Facts facts) {
		List<String> codes = new ArrayList<>();
		for (Action action : ACTIONS) {
			if (refusal(action, actor, expense, facts) == null) codes.add(action.code());
		}
		return codes;
	}

	/** Refuse l'action avec le bon code d'erreur (409 etat, 403 droit ou separation). */
	static void require(String code, Actor actor, Expense expense, Facts facts) {
		Action action = ACTIONS.stream().filter(item -> item.code().equals(code)).findFirst()
				.orElseThrow(() -> new ConflictException("Action inconnue : " + code));
		ApiException refusal = refusal(action, actor, expense, facts);
		if (refusal != null) throw refusal;
	}

	private static ApiException refusal(Action action, Actor actor, Expense expense, Facts facts) {
		Status status = expense.getStatus();
		Kind kind = expense.getKind();
		boolean requester = actor.userId().equals(expense.getRequestedBy());

		// Etat et circuit.
		if (!action.kinds().contains(kind) || !action.from().contains(status)) {
			return new ConflictException("Action « " + action.code() + " » impossible à l'état " + status + ".");
		}

		// Droit de l'etape.
		String permission = "reject".equals(action.code()) ? REJECT_PERMISSION.get(status) : action.permission();
		if (permission != null && !actor.has(permission)) {
			return new ApiException(ErrorCode.ACCESS_DENIED, "Droit requis : " + permission);
		}

		return switch (action.code()) {
			// Le demandeur seul modifie, soumet, annule et justifie sa demande.
			case "update", "submit", "cancel", "justify" -> requester ? null
					: new ApiException(ErrorCode.ACCESS_DENIED, "Seul le demandeur peut faire cette action.");
			case "validate" -> validationRefusal(actor, requester, facts.requesterIsCoordinator());
			case "pay", "disburse" -> requester || actor.userId().equals(expense.getValidatedBy())
					? new ApiException(ErrorCode.ACCESS_DENIED, "Le demandeur et l'approbateur ne paient pas (R3).")
					: null;
			case "check-justification", "settle" -> requester
					? new ApiException(ErrorCode.ACCESS_DENIED, "Vous ne pouvez pas traiter votre propre demande (R3).")
					: null;
			// Rejet a l'approbation : meme regle que l'approbation ; ensuite, ni le demandeur ni l'approbateur.
			case "reject" -> status == SUBMITTED ? validationRefusal(actor, requester, facts.requesterIsCoordinator())
					: requester ? new ApiException(ErrorCode.ACCESS_DENIED, "Vous ne pouvez pas traiter votre propre demande (R3).")
					: null;
			default -> null;
		};
	}

	/** R1, R2, R3 : le coordinateur valide ; le directeur seulement si le demandeur est coordinateur. */
	private static ApiException validationRefusal(Actor actor, boolean requester, boolean requesterIsCoordinator) {
		if (requester) {
			return new ApiException(ErrorCode.SELF_VALIDATION_FORBIDDEN,
					"Vous ne pouvez pas approuver votre propre demande : elle est transmise au directeur.");
		}
		boolean coordinator = actor.roles().contains("COORD") || actor.roles().contains("COORD_BIS");
		if (!coordinator && !requesterIsCoordinator) {
			return new ApiException(ErrorCode.ACCESS_DENIED,
					"L'approbation revient au coordinateur ; le directeur approuve seulement les demandes d'un coordinateur.");
		}
		return null;
	}
}
