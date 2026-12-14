// DTO d'un avancement de mesure d'attenuation (M9, B39).
package com.ong.se.risk.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Une mise a jour d'avancement : commentaire, taux, etat, preuve et auteur. */
public record MitigationUpdateView(
		UUID id,
		UUID mitigationId,
		Integer progress,
		String status,
		String progressComment,
		UUID evidenceDocumentId,
		UUID createdBy,
		Instant createdAt
) {
}
