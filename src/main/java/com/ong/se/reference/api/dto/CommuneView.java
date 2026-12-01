// Classe Java CommuneView du backend S&E.
package com.ong.se.reference.api.dto;

import java.util.UUID;

import com.ong.se.reference.domain.Commune;

public record CommuneView(UUID id, UUID departmentId, String code, String name, boolean active) {

	public static CommuneView from(Commune commune) {
		return new CommuneView(commune.getId(), commune.getDepartment().getId(), commune.getCode(), commune.getName(),
				commune.isActive());
	}
}
