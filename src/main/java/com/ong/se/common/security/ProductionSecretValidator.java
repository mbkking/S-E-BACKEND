// Validation des secrets obligatoires au demarrage en production.
package com.ong.se.common.security;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;

/**
 * Refuse le demarrage en profil {@code prod} si un secret obligatoire est
 * absent ou egal a une valeur de developpement dangereuse. Le but est d'eviter
 * qu'un mot de passe de base de donnees en clair ou une cle TOTP par defaut
 * parte accidentellement en production.
 */
@Component
public class ProductionSecretValidator {

	/** Mot de passe de developpement historiquement present dans les fichiers de configuration. */
	private static final String DEVELOPMENT_DB_PASSWORD = "mouba12345";

	private final Environment environment;

	public ProductionSecretValidator(Environment environment) {
		this.environment = environment;
	}

	@PostConstruct
	void validate() {
		if (!environment.acceptsProfiles(Profiles.of("prod"))) {
			return;
		}
		String dbPassword = environment.getProperty("spring.datasource.password");
		if (dbPassword == null || dbPassword.isBlank()) {
			throw new IllegalStateException(
					"DB_PASSWORD est obligatoire en production (aucun mot de passe de base de donnees par defaut).");
		}
		if (DEVELOPMENT_DB_PASSWORD.equals(dbPassword)) {
			throw new IllegalStateException(
					"DB_PASSWORD ne doit pas conserver la valeur de developpement en production.");
		}
		String totpKey = environment.getProperty("app.security.totp-key");
		if (totpKey == null || totpKey.isBlank()) {
			throw new IllegalStateException(
					"app.security.totp-key (TOTP_ENCRYPTION_KEY) est obligatoire en production.");
		}
	}
}
