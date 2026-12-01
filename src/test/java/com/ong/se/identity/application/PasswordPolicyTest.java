package com.ong.se.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;

/**
 * E4 — politique de mot de passe N-01 : 12 caractères minimum, aucune règle de
 * composition artificielle, liste de mots de passe compromis locale. Le mot de
 * passe n'apparaît jamais dans le message d'erreur.
 */
class PasswordPolicyTest {

	private final PasswordPolicy policy = new PasswordPolicy();

	@Test
	void rejectsShorterThanTwelveCharacters() {
		ApiException ex = assertThrows(ApiException.class, () -> policy.validate("court123456", "newPassword"));

		assertEquals(ErrorCode.VALIDATION_ERROR, ex.errorCode());
		assertEquals("newPassword", ex.fieldErrors().get(0).field());
		assertEquals("PASSWORD_TOO_SHORT", ex.fieldErrors().get(0).code());
		assertTrue(!ex.getMessage().contains("court123456"));
	}

	@Test
	void rejectsNullPassword() {
		ApiException ex = assertThrows(ApiException.class, () -> policy.validate(null, "newPassword"));

		assertEquals("PASSWORD_TOO_SHORT", ex.fieldErrors().get(0).code());
	}

	@Test
	void rejectsCompromisedPasswordRegardlessOfCase() {
		ApiException ex = assertThrows(ApiException.class,
				() -> policy.validate("Password1234", "newPassword"));

		assertEquals(ErrorCode.VALIDATION_ERROR, ex.errorCode());
		assertEquals("PASSWORD_COMPROMISED", ex.fieldErrors().get(0).code());
		assertTrue(!ex.getMessage().contains("Password1234"));
	}

	@Test
	void rejectsPasswordLongerThanTheMaximum() {
		ApiException ex = assertThrows(ApiException.class,
				() -> policy.validate("a".repeat(201), "newPassword"));

		assertEquals("PASSWORD_TOO_LONG", ex.fieldErrors().get(0).code());
	}

	@Test
	void acceptsLongPasswordsWithoutArtificialCompositionRules() {
		// Pas de majuscule imposée, pas de symbole, pas de chiffre : N-01 interdit
		// la composition artificielle, seule la longueur et la déni-liste comptent.
		assertDoesNotThrow(() -> policy.validate("phrase de passe entierement en minuscules", "newPassword"));
		assertDoesNotThrow(() -> policy.validate("MotDePasseDeTravailSansChiffre", "newPassword"));
	}
}
