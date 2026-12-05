// Composant de chiffrement des secrets sensibles stockes en base (TOTP).
package com.ong.se.common.security;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

/**
 * Chiffre les secrets sensibles (graine TOTP) avec AES-GCM avant stockage.
 *
 * <p>La cle provient de {@code app.security.totp-key} (base64, au moins 32
 * octets). Elle doit etre fournie par un gestionnaire de secrets en production.
 * En l'absence de cle, un demarrage en profil {@code prod} est refuse ; hors
 * production une cle de developpement deterministe est utilisee avec un
 * avertissement explicite.</p>
 *
 * <p>Les valeurs chiffrees sont prefixees par {@code enc:v1:}. Une valeur sans
 * prefixe est consideree comme historique (developpement) et renvoyee telle
 * quelle pour ne pas casser les jeux de donnees locaux.</p>
 */
@Component
public class SecretCipher {

	private static final Logger log = LoggerFactory.getLogger(SecretCipher.class);

	private static final String PREFIX = "enc:v1:";

	private static final int IV_LENGTH = 12;

	private static final int TAG_BITS = 128;

	private static final String DEV_SEED = "se-backend-dev-totp-encryption-key";

	private final SecretKeySpec key;

	private final SecureRandom random = new SecureRandom();

	public SecretCipher(@Value("${app.security.totp-key:}") String configuredKey, Environment environment) {
		boolean prod = environment.acceptsProfiles(Profiles.of("prod"));
		String material = configuredKey == null ? "" : configuredKey.trim();
		if (material.isEmpty()) {
			if (prod) {
				throw new IllegalStateException(
						"app.security.totp-key est obligatoire en production (cle AES-GCM base64 >= 32 octets).");
			}
			material = Base64.getEncoder().encodeToString(deriveDevKey());
			log.warn("app.security.totp-key absent : cle TOTP de developpement utilisee. "
					+ "Ne jamais utiliser cette configuration en production.");
		}
		this.key = new SecretKeySpec(decodeKey(material), "AES");
	}

	private static byte[] deriveDevKey() {
		try {
			return MessageDigest.getInstance("SHA-256").digest(DEV_SEED.getBytes(StandardCharsets.UTF_8));
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException("SHA-256 indisponible", ex);
		}
	}

	private static byte[] decodeKey(String material) {
		byte[] decoded;
		try {
			decoded = Base64.getDecoder().decode(material);
		}
		catch (IllegalArgumentException ex) {
			throw new IllegalStateException("app.security.totp-key doit etre encode en base64.", ex);
		}
		if (decoded.length < 32) {
			throw new IllegalStateException("app.security.totp-key doit contenir au moins 32 octets.");
		}
		byte[] normalized = new byte[32];
		System.arraycopy(decoded, 0, normalized, 0, 32);
		return normalized;
	}

	public boolean isEncrypted(String value) {
		return value != null && value.startsWith(PREFIX);
	}

	public String encrypt(String plaintext) {
		if (plaintext == null) {
			return null;
		}
		try {
			byte[] iv = new byte[IV_LENGTH];
			random.nextBytes(iv);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
			byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
			ByteBuffer buffer = ByteBuffer.allocate(iv.length + encrypted.length);
			buffer.put(iv);
			buffer.put(encrypted);
			return PREFIX + Base64.getEncoder().encodeToString(buffer.array());
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException("Chiffrement du secret impossible.", ex);
		}
	}

	public String decrypt(String stored) {
		if (stored == null || !stored.startsWith(PREFIX)) {
			return stored;
		}
		try {
			byte[] payload = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
			ByteBuffer buffer = ByteBuffer.wrap(payload);
			byte[] iv = new byte[IV_LENGTH];
			buffer.get(iv);
			byte[] encrypted = new byte[buffer.remaining()];
			buffer.get(encrypted);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
			return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
		}
		catch (GeneralSecurityException | IllegalArgumentException ex) {
			throw new IllegalStateException("Dechiffrement du secret impossible.", ex);
		}
	}
}
