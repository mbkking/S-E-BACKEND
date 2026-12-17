// Classe Java RegionView du backend S&E.
package com.ong.se.reference.api.dto;

import java.util.UUID;

import com.ong.se.reference.domain.Region;

public record RegionView(UUID id, UUID countryId, String code, String name, boolean active) {

	public static RegionView from(Region region) {
		UUID countryId = region.getCountry() == null ? null : region.getCountry().getId();
		return new RegionView(region.getId(), countryId, region.getCode(), region.getName(), region.isActive());
	}
}
