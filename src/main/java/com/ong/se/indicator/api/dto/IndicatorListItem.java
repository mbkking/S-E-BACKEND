// DTO IndicatorListItem du module M3.
package com.ong.se.indicator.api.dto;

import java.util.UUID;

public record IndicatorListItem(
		UUID id,
		UUID projectId,
		String code,
		String title,
		String type,
		String level,
		String unit,
		String frequency,
		String status,
		UUID managerId,
		boolean active) {
}
