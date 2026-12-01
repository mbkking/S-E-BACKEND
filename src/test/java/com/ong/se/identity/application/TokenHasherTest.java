package com.ong.se.identity.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * E3 — jetons opaques de rafraîchissement et empreintes SHA-256 (V7).
 */
class TokenHasherTest {

	private final TokenHasher hasher = new TokenHasher();

	@Test
	void generatesUniqueOpaqueTokens() {
		String first = hasher.newRefreshToken();
		String second = hasher.newRefreshToken();

		assertNotEquals(first, second);
		// 256 bits encodés base64url sans padding = 43 caractères.
		assertEquals(43, first.length());
		assertTrue(first.matches("[A-Za-z0-9_-]+"), "encodage base64url attendu");
	}

	@Test
	void hashesToLowercaseHexaWith64Characters() {
		String hash = hasher.sha256Hex("agent@ong.org");

		assertEquals(64, hash.length());
		assertTrue(hash.matches("[0-9a-f]{64}"));
	}

	@Test
	void hashIsDeterministic() {
		assertEquals(hasher.sha256Hex("agent@ong.org"), hasher.sha256Hex("agent@ong.org"));
	}

	@Test
	void hashDiffersForDifferentInputs() {
		assertNotEquals(hasher.sha256Hex("a@ong.org"), hasher.sha256Hex("b@ong.org"));
	}

	@Test
	void storedHashNeverContainsTheRawToken() {
		String token = hasher.newRefreshToken();
		String hash = hasher.sha256Hex(token);

		assertNotEquals(token, hash);
		assertTrue(!hash.contains(token));
	}
}
