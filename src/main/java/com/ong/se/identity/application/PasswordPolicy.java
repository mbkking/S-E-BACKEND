// Classe Java PasswordPolicy du backend S&E.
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

@Component
public class PasswordPolicy {

	public static final int MIN_LENGTH = 12;

	public static final int MAX_LENGTH = 200;

	private static final String RESOURCE = "security/password-denylist.txt";

	private static final String TOO_SHORT = "PASSWORD_TOO_SHORT";

	private static final String TOO_LONG = "PASSWORD_TOO_LONG";

	private static final String COMPROMISED = "PASSWORD_COMPROMISED";

	private final Set<String> denied;

	public PasswordPolicy() {
		this.denied = load();
	}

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

			return values;
		}
		return Set.copyOf(values);
	}
}
