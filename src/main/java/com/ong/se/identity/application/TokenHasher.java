package com.ong.se.identity.application;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

import org.springframework.stereotype.Component;

/**
 * Génère les jetons opaques de rafraîchissement et leurs empreintes.
 *
 * <p>Le jeton est un secret aléatoire de 256 bits encodé base64url ; seule
 * l'empreinte SHA-256 hexadécimale est persistée (V7). Argon2 n'apporte pas de
 * gain sur un secret aléatoire à forte entropie et compliquerait la recherche
 * O(1) par empreinte unique — hypothèse N-02 à confirmer en revue sécurité.</p>
 */
@Component
public class TokenHasher {

	private static final int TOKEN_BYTES = 32;

	private static final SecureRandom RANDOM = new SecureRandom();

	public String newRefreshToken() {
		byte[] bytes = new byte[TOKEN_BYTES];
		RANDOM.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	public String sha256Hex(String value) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hash = digest.digest(value.getBytes(StandardCharsets.UTF_8));
			StringBuilder hex = new StringBuilder(hash.length * 2);
			for (byte b : hash) {
				hex.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
			}
			return hex.toString();
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 indisponible", ex);
		}
	}
}
