// Vue d'un pays du referentiel geographique.
package com.ong.se.reference.api.dto;

import java.util.UUID;

import com.ong.se.reference.domain.Country;

public record CountryView(UUID id, String code, String name, boolean active) {

	public static CountryView from(Country country) {
		return new CountryView(country.getId(), country.getCode(), country.getName(), country.isActive());
	}
}
