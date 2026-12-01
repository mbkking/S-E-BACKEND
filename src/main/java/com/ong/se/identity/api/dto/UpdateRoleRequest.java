// Classe Java UpdateRoleRequest du backend S&E.
package com.ong.se.identity.api.dto;

import java.util.LinkedHashSet;
import java.util.Set;

import com.ong.se.common.error.ValidationException;

import com.fasterxml.jackson.annotation.JsonAnySetter;

public class UpdateRoleRequest {

	private String name;

	private String description;

	private final Set<String> provided = new LinkedHashSet<>();

	public void setName(String name) {
		this.name = name;
		this.provided.add("name");
	}

	public void setDescription(String description) {
		this.description = description;
		this.provided.add("description");
	}

	@JsonAnySetter
	public void rejectUnknown(String field, Object value) {
		throw new ValidationException(field, "champ non autorisé");
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public Set<String> getProvided() {
		return provided;
	}
}
