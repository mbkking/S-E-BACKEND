// Classe Java VillageView du backend S&E.
package com.ong.se.reference.api.dto;

import java.util.UUID;

import com.ong.se.reference.domain.Village;

public record VillageView(UUID id, UUID communeId, String code, String name, boolean active) {

	public static VillageView from(Village village) {
		return new VillageView(village.getId(), village.getCommune().getId(), village.getCode(), village.getName(),
				village.isActive());
	}
}
