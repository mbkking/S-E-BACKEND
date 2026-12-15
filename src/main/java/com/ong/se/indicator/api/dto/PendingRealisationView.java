package com.ong.se.indicator.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Mesure soumise que l'utilisateur peut valider (il n'en est pas l'auteur). */
public record PendingRealisationView(
		UUID id,
		UUID indicatorId,
		String indicatorCode,
		String indicatorTitle,
		String unit,
		UUID projectId,
		String projectCode,
		String projectName,
		BigDecimal value,
		String textValue,
		LocalDate periodStart,
		LocalDate periodEnd,
		String submittedByName,
		Instant submittedAt) {
}
