package com.ong.se.identity.application;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.FieldErrorItem;

/**
 * Politique de mot de passe (N-01) : minimum 12 caractères, aucune règle de
 * composition artificielle (majuscule/symbole imposés) et refus des mots de
 * passe compromis les plus courants.
 *
 * <p>La liste est <strong>locale</strong> ({@code classpath:security/password-denylist.txt}),
 * sans appel réseau : elle couvre les mots les plus repris et reste
 * extensible par simple mise à jour de la ressource. Une vérification en ligne
 * (type HaveIBeenPwned en k-anonymat) reste un point ouvert — cf. le suivi
 * d'avancement.</p>
 */
@Component
public class PasswordPolicy {

	/** Longueur minimale imposée par N-01. */
	public static final int MIN_LENGTH = 12;

	/** Longueur maximale, alignée sur la validation d'entrée (anti-abus de hachage). */
	public static final int MAX_LENGTH = 200;

	private static final String RESOURCE = "security/password-denylist.txt";

	private static final String TOO_SHORT = "PASSWORD_TOO_SHORT";

	private static final String TOO_LONG = "PASSWORD_TOO_LONG";

	private static final String COMPROMISED = "PASSWORD_COMPROMISED";

	private final Set<String> denied;

	public PasswordPolicy() {
		this.denied = load();
	}

	/**
	 * Contrôle le mot de passe et lève une erreur de champ en cas de refus.
	 *
	 * @param password mot de passe candidat, jamais journalisé
	 * @param field    nom du champ à exposer dans {@code fieldErrors}
	 */
	public void validate(String password, String field) {
		if (password == null || password.length() < MIN_LENGTH) {
			throw policyError(field, TOO_SHORT,
					"Le mot de passe doit contenir au moins " + MIN_LENGTH + " caractères.");
		}
		if (password.length() > MAX_LENGTH) {
			throw policyError(field, TOO_LONG,
					"Le mot de passe ne doit pas dépasser " + MAX_LENGTH + " caractères.");
		}
		if (denied.contains(password.toLowerCase(Locale.ROOT))) {
			throw policyError(field, COMPROMISED, "Ce mot de passe est trop courant.");
		}
	}

	private static ApiException policyError(String field, String code, String message) {
		return new ApiException(ErrorCode.VALIDATION_ERROR, message,
				List.of(new FieldErrorItem(field, code, message)));
	}

	private static Set<String> load() {
		Set<String> values = new HashSet<>();
		try (InputStream stream = PasswordPolicy.class.getClassLoader().getResourceAsStream(RESOURCE)) {
			if (stream == null) {
				return values;
			}
			try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
				String line;
				while ((line = reader.readLine()) != null) {
					String value = line.trim();
					if (value.isEmpty() || value.startsWith("#")) {
						continue;
					}
					values.add(value.toLowerCase(Locale.ROOT));
				}
			}
		}
		catch (IOException ex) {
			// Une liste illisible ne doit pas casser l'application : la
			// longueur minimale reste appliquée.
			return values;
		}
		return Set.copyOf(values);
	}
}
