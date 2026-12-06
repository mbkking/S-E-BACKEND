// DTO DashboardFilter du module M6 : filtres communs des tableaux de bord.
package com.ong.se.dashboard.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Filtres communs M6. Les champs ajoutés en finalisation restent optionnels
 * afin de conserver la compatibilité des clients existants.
 */
public record DashboardFilter(
		List<UUID> projectIds,
		LocalDate from,
		LocalDate to,
		List<UUID> regionIds,
		List<UUID> componentIds,
		String groupBy,
		UUID organizationId,
		UUID donorId,
		List<String> statuses,
		List<String> indicatorLevels,
		String zoneLevel,
		String granularity,
		List<UUID> indicatorIds,
		String profile) {
}
