// Types de bailleurs du module M1 Projets et programmes.
package com.ong.se.project.domain;

import java.util.Locale;

public enum DonorType {
	BILATERAL,
	MULTILATERAL,
	FOUNDATION,
	PRIVATE,
	NGO,
	GOVERNMENT,
	INDIVIDUAL,
	OTHER;

	public static DonorType parse(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String normalized = value.trim().toUpperCase(Locale.ROOT)
				.replace('-', '_')
				.replace(' ', '_');
		return switch (normalized) {
			case "BILATERAL" -> BILATERAL;
			case "MULTILATERAL" -> MULTILATERAL;
			case "FONDATION", "FOUNDATION" -> FOUNDATION;
			case "PRIVE", "PRIVATE" -> PRIVATE;
			case "ONG", "NGO" -> NGO;
			case "GOUVERNEMENT", "GOVERNMENT", "ETAT" -> GOVERNMENT;
			case "INDIVIDU", "INDIVIDUAL" -> INDIVIDUAL;
			case "AUTRE", "OTHER" -> OTHER;
			default -> throw new IllegalArgumentException("Type de bailleur invalide: " + value);
		};
	}
}
