// Calcul partage des quantites validees d'une activite (M5).
package com.ong.se.execution.application;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.ong.se.execution.domain.ActivityProgress;
import com.ong.se.execution.domain.ProgressStatus;

/**
 * Regles de totalisation des avancements.
 *
 * <p>Une version corrective validee remplace la declaration d'origine : la
 * quantite de l'origine ne doit plus etre comptee, sinon la correction
 * s'ajouterait au lieu de se substituer (B29).</p>
 */
public final class ProgressTotals {

	private ProgressTotals() {
	}

	/**
	 * Somme des quantites validees en excluant les declarations remplacees par
	 * une version corrective elle-meme validee.
	 */
	public static BigDecimal validatedQuantity(List<ActivityProgress> progresses) {
		BigDecimal total = BigDecimal.ZERO;
		for (ActivityProgress progress : activeValidated(progresses)) {
			if (progress.getQuantityCompleted() != null) {
				total = total.add(progress.getQuantityCompleted());
			}
		}
		return total;
	}

	/**
	 * Declarations validees qui ne sont pas remplacees par une version
	 * corrective validee.
	 */
	public static List<ActivityProgress> activeValidated(List<ActivityProgress> progresses) {
		if (progresses == null || progresses.isEmpty()) {
			return List.of();
		}
		Set<UUID> superseded = new HashSet<>();
		for (ActivityProgress progress : progresses) {
			if (progress.getStatus() == ProgressStatus.VALIDATED && progress.getCorrectiveOf() != null) {
				superseded.add(progress.getCorrectiveOf().getId());
			}
		}
		List<ActivityProgress> active = new ArrayList<>();
		for (ActivityProgress progress : progresses) {
			if (progress.getStatus() == ProgressStatus.VALIDATED && !superseded.contains(progress.getId())) {
				active.add(progress);
			}
		}
		return active;
	}
}
