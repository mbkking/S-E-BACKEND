// Classe Java RegionView du backend S&E.
package com.ong.se.reference.api.dto;

import java.util.UUID;

import com.ong.se.reference.domain.Region;

public record RegionView(UUID id, String code, String name, boolean active) {

	public static RegionView from(Region region) {
		return new RegionView(region.getId(), region.getCode(), region.getName(), region.isActive());
	}
}
