// DTO LogframeView du module M2.
package com.ong.se.logframe.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Vue complete d'une version de cadre logique, destinee aux formulaires et a la
 * restitution frontend : theorie du changement, metadonnees de workflow,
 * resultats hierarchises, hypotheses et liens.
 */
public record LogframeView(
		UUID id,
		UUID projectId,
		int versionNumber,
		String status,
		String title,
		String description,
		String problemStatement,
		String causes,
		String expectedChanges,
		String resultChain,
		String externalConditions,
		UUID createdBy,
		Instant submittedAt,
		UUID submittedBy,
		Instant validatedAt,
		UUID validatedBy,
		Instant publishedAt,
		UUID publishedBy,
		UUID sourceLogframeId,
		Instant createdAt,
		Instant updatedAt,
		List<ResultView> results) {

	public record ResultView(
			UUID id,
			UUID logframeId,
			UUID projectId,
			UUID parentResultId,
			String level,
			String code,
			String title,
			String description,
			int sortOrder,
			UUID managerId,
			String managerName,
			LocalDate startDate,
			LocalDate endDate,
			String status,
			String verificationSources,
			Set<UUID> activityIds,
			Set<UUID> indicatorIds,
			Set<UUID> riskIds,
			Set<UUID> objectiveIds,
			List<AssumptionView> assumptions) {
	}
}
