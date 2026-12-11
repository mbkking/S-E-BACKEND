// DTO TheoryOfChangeView du module M2.
package com.ong.se.logframe.api.dto;

import java.util.List;
import java.util.UUID;

/**
 * Restitution structuree de la theorie du changement. Aucune table
 * supplementaire : la vue agrege le cadre logique, ses resultats, ses
 * hypotheses/conditions externes et les liens vers les interventions M1.
 */
public record TheoryOfChangeView(
		UUID logframeId,
		UUID projectId,
		int versionNumber,
		String status,
		String problemStatement,
		String causes,
		String expectedChanges,
		String resultChain,
		String externalConditions,
		List<LogframeView.ResultView> results,
		List<AssumptionView> assumptions,
		List<ChangeLink> changes,
		List<InterventionLink> interventions,
		List<CausalLinkView> causalLinks) {

	public record ChangeLink(UUID resultId, String level, String code, String title, UUID parentResultId) {
	}

	public record InterventionLink(UUID resultId, UUID activityId) {
	}
}
