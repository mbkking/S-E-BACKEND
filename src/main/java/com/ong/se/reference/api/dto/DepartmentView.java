// Classe Java DepartmentView du backend S&E.
package com.ong.se.reference.api.dto;

import java.util.UUID;

import com.ong.se.reference.domain.Department;

public record DepartmentView(UUID id, UUID regionId, String code, String name, boolean active) {

	public static DepartmentView from(Department department) {
		return new DepartmentView(department.getId(), department.getRegion().getId(), department.getCode(),
				department.getName(), department.isActive());
	}
}
