// Regles du circuit de la depense : etats, droits et separation des taches (M11, lot 2).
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
 * interdite, {@link #available} liste exactement les actions permises (critere 11 de la
 * specification). Regles :
 * <ul>
 * <li>R1 : le decaissement ou le paiement n'est possible qu'apres la validation ;</li>
 * <li>R2 : le directeur ne valide que les demandes faites par un coordinateur ;</li>
 * <li>R3 : personne ne controle, valide, ordonne, paie ou decaisse une depense qu'il a demandee ;
 * le valideur ne decaisse ni ne paie ;</li>
 * <li>R4 : celui qui ordonne un paiement ne l'execute pas.</li>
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
	record Facts(boolean endorsementRequired, boolean purchaseOrderReady, boolean requesterIsCoordinator) {
	}

	/** Une action : circuits concernes, etats de depart, droit requis. */
	private record Action(String code, Set<Kind> kinds, Set<Status> from, String permission) {
	}

	private static final Set<Kind> ALL = EnumSet.allOf(Kind.class);

	private static final List<Action> ACTIONS = List.of(
			new Action("update", ALL, EnumSet.of(DRAFT), "expense:request"),
			new Action("submit", ALL, EnumSet.of(DRAFT), "expense:request"),
			new Action("cancel", ALL, EnumSet.of(DRAFT), "expense:request"),
			new Action("impute", ALL, EnumSet.of(SUBMITTED), "expense:impute"),
			new Action("check", EnumSet.of(PURCHASE_ORDER, ADVANCE), EnumSet.of(IMPUTED), "expense:check"),
			new Action("purchase-order", EnumSet.of(PURCHASE_ORDER), EnumSet.of(CHECKED), "purchase_order:prepare"),
			new Action("sign-po", EnumSet.of(PURCHASE_ORDER), EnumSet.of(CHECKED), "purchase_order:sign"),
			new Action("endorse", EnumSet.of(PURCHASE_ORDER), EnumSet.of(COMMITTED), "purchase_order:endorse"),
			new Action("validate", ALL, EnumSet.of(COMMITTED, ENDORSED, IMPUTED, CHECKED), "expense:validate"),
			new Action("delivery", EnumSet.of(PURCHASE_ORDER), EnumSet.of(VALIDATED), "delivery:record"),
			new Action("invoice", EnumSet.of(PURCHASE_ORDER), EnumSet.of(DELIVERED), "invoice:record"),
			new Action("order-payment", EnumSet.of(PURCHASE_ORDER), EnumSet.of(LIQUIDATED), "payment:order"),
			new Action("pay", EnumSet.of(PURCHASE_ORDER), EnumSet.of(PAYMENT_ORDERED), "payment:execute"),
			new Action("disburse", EnumSet.of(PETTY, ADVANCE), EnumSet.of(VALIDATED), "payment:execute"),
			new Action("justify", EnumSet.of(PETTY, ADVANCE), EnumSet.of(DISBURSED), "expense:justify"),
			new Action("check-justification", EnumSet.of(PETTY, ADVANCE), EnumSet.of(JUSTIFIED), "expense:impute"),
			new Action("settle", EnumSet.of(ADVANCE), EnumSet.of(CHECKED_JUSTIFICATION), "advance:settle"),
			new Action("reject", ALL, EnumSet.of(SUBMITTED, IMPUTED, CHECKED, COMMITTED, ENDORSED, VALIDATED,
					DELIVERED, LIQUIDATED, PAYMENT_ORDERED, JUSTIFIED), null));

	/** Droit de rejeter : celui de l'etape en attente. */
	private static final Map<Status, String> REJECT_PERMISSION = Map.ofEntries(
			Map.entry(SUBMITTED, "expense:impute"),
			Map.entry(COMMITTED, "purchase_order:endorse"),
			Map.entry(ENDORSED, "expense:validate"),
			Map.entry(DELIVERED, "invoice:record"),
			Map.entry(LIQUIDATED, "payment:order"),
			Map.entry(PAYMENT_ORDERED, "payment:execute"),
			Map.entry(JUSTIFIED, "expense:impute"));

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
		if (!action.kinds().contains(kind) || !action.from().contains(status) || !stateFits(action.code(), kind, status, facts)) {
			return new ConflictException("Action « " + action.code() + " » impossible a l'etat " + status + ".");
		}

		// Droit de l'etape.
		String permission = "reject".equals(action.code()) ? rejectPermission(kind, status) : action.permission();
		if (permission != null && !actor.has(permission)) {
			return new ApiException(ErrorCode.ACCESS_DENIED, "Droit requis : " + permission);
		}

		return switch (action.code()) {
			// Le demandeur seul modifie, soumet, annule et justifie sa demande.
			case "update", "submit", "cancel", "justify" -> requester ? null
					: new ApiException(ErrorCode.ACCESS_DENIED, "Seul le demandeur peut faire cette action.");
			case "validate" -> validationRefusal(actor, requester, facts.requesterIsCoordinator());
			case "pay" -> paymentRefusal(actor, expense, requester);
			case "disburse" -> requester || actor.userId().equals(expense.getValidatedBy())
					? new ApiException(ErrorCode.ACCESS_DENIED, "Le demandeur et le valideur ne decaissent pas (R3).")
					: null;
			// Le demandeur ne fait aucune etape de controle ni de decision sur sa propre depense (R3).
			case "impute", "check", "sign-po", "order-payment", "check-justification", "settle", "reject" -> requester
					? new ApiException(ErrorCode.ACCESS_DENIED, "Vous ne pouvez pas traiter votre propre demande (R3).")
					: null;
			default -> null;
		};
	}

	/** Etat de depart propre a certaines actions selon le circuit. */
	private static boolean stateFits(String code, Kind kind, Status status, Facts facts) {
		return switch (code) {
			case "validate" -> switch (kind) {
				case PURCHASE_ORDER -> status == ENDORSED || (!facts.endorsementRequired() && status == COMMITTED);
				case PETTY -> status == IMPUTED;
				case ADVANCE -> status == CHECKED;
			};
			case "sign-po" -> facts.purchaseOrderReady();
			case "reject" -> rejectPermission(kind, status) != null;
			default -> true;
		};
	}

	private static String rejectPermission(Kind kind, Status status) {
		return switch (status) {
			case IMPUTED -> kind == PETTY ? "expense:validate" : "expense:check";
			case CHECKED -> kind == ADVANCE ? "expense:validate" : "purchase_order:sign";
			case VALIDATED -> kind == PURCHASE_ORDER ? "delivery:record" : "payment:execute";
			default -> REJECT_PERMISSION.get(status);
		};
	}

	/** R1, R2, R3 : le coordinateur valide ; le directeur seulement si le demandeur est coordinateur. */
	private static ApiException validationRefusal(Actor actor, boolean requester, boolean requesterIsCoordinator) {
		if (requester) {
			return new ApiException(ErrorCode.SELF_VALIDATION_FORBIDDEN,
					"Vous ne pouvez pas valider votre propre demande : elle est transmise au directeur.");
		}
		boolean coordinator = actor.roles().contains("COORD") || actor.roles().contains("COORD_BIS");
		if (!coordinator && !requesterIsCoordinator) {
			return new ApiException(ErrorCode.ACCESS_DENIED,
					"La validation revient au coordinateur ; le directeur valide seulement les demandes d'un coordinateur.");
		}
		return null;
	}

	/** R3 et R4 : ni le demandeur, ni le valideur, ni l'ordonnateur n'executent le paiement. */
	private static ApiException paymentRefusal(Actor actor, Expense expense, boolean requester) {
		if (actor.userId().equals(expense.getPaymentOrderedBy())) {
			return new ApiException(ErrorCode.PAYMENT_SEPARATION_REQUIRED,
					"Vous avez ordonne ce paiement : un autre que vous doit l'executer (R4).");
		}
		if (requester || actor.userId().equals(expense.getValidatedBy())) {
			return new ApiException(ErrorCode.ACCESS_DENIED, "Le demandeur et le valideur ne paient pas (R3).");
		}
		return null;
	}
}
