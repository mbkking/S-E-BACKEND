package com.ong.se.identity.api.dto;

import java.util.LinkedHashSet;
import java.util.Set;

import com.ong.se.common.error.ValidationException;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/**
 * Modification de profil {@code PATCH /users/{userId}} (E6, U-02) : seuls les
 * champs de profil/coordonnées sont recevables. Le statut est explicitement
 * refusé (B-08 : seules les commandes {@code activate}/{@code deactivate} le
 * modifient) ; tout champ inconnu est rejeté (400).
 *
 * <p>La classe trace les champs réellement présents dans le corps : un champ
 * absent signifie « inchangé ».</p>
 */
public class UpdateUserRequest {

	private String firstName;

	private String lastName;

	private String phone;

	private String email;

	private Boolean active;

	private final Set<String> provided = new LinkedHashSet<>();

	public void setFirstName(String firstName) {
		this.firstName = firstName;
		this.provided.add("firstName");
	}

	public void setLastName(String lastName) {
		this.lastName = lastName;
		this.provided.add("lastName");
	}

	public void setPhone(String phone) {
		this.phone = phone;
		this.provided.add("phone");
	}

	public void setEmail(String email) {
		this.email = email;
		this.provided.add("email");
	}

	public void setActive(Boolean active) {
		this.active = active;
		this.provided.add("active");
	}

	/** Tout champ non déclaré est une erreur 400 : contrat strict (U-02). */
	@JsonAnySetter
	public void rejectUnknown(String field, Object value) {
		throw new ValidationException(field, "champ non autorisé");
	}

	public String getFirstName() {
		return firstName;
	}

	public String getLastName() {
		return lastName;
	}

	public String getPhone() {
		return phone;
	}

	public String getEmail() {
		return email;
	}

	public Boolean getActive() {
		return active;
	}

	public Set<String> getProvided() {
		return provided;
	}
}
