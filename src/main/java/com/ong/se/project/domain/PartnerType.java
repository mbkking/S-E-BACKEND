// Types de partenaires du module M1 Projets et programmes.
//
// Les bailleurs financiers ne sont pas des partenaires : ils sont geres par
// l'entite Donor. Partner couvre la mise en oeuvre, les institutions et les
// autres parties prenantes, dont les regles metier different.
package com.ong.se.project.domain;

import java.util.Locale;

public enum PartnerType {
	IMPLEMENTATION,
	INSTITUTIONAL,
	OTHER;

	public static PartnerType parse(String value) {
		if (value == null || value.isBlank()) {
			return OTHER;
		}
		String normalized = value.trim().toUpperCase(Locale.ROOT)
				.replace('-', '_')
				.replace(' ', '_');
		return switch (normalized) {
			case "IMPLEMENTATION", "MISE_EN_OEUVRE", "OPERATIONNEL", "ONG", "NGO" -> IMPLEMENTATION;
			case "INSTITUTIONAL", "INSTITUTIONNEL" -> INSTITUTIONAL;
			case "OTHER", "AUTRE", "PARTIE_PRENANTE" -> OTHER;
			default -> throw new IllegalArgumentException("Type de partenaire invalide: " + value);
		};
	}
}
