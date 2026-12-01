package com.ong.se.identity.api.dto;

import java.util.LinkedHashSet;
import java.util.Set;

import com.ong.se.common.error.ValidationException;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/**
 * Modification de libellé {@code PATCH /roles/{roleId}} (E6, U-06) : libellé et
 * description seulement. Le code est immuable et les rôles système sont
 * protégés (B-07) — refus côté service. Tout champ inconnu est rejeté (400).
 */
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

	/** Tout champ non déclaré (dont {@code code}) est une erreur 400. */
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
