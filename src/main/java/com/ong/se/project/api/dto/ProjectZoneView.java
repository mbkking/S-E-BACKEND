// DTO ProjectZoneView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.util.UUID;

public record ProjectZoneView(
		UUID id,
		String level,
		UUID regionId, String regionCode, String regionName,
		UUID departmentId, String departmentCode, String departmentName,
		UUID communeId, String communeCode, String communeName,
		UUID villageId, String villageCode, String villageName
) {
}
