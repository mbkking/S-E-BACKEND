package com.ong.se.common.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Charge la paire de clés JWT depuis une valeur PEM inline ou un fichier monté
 * hors dépôt. En l'absence de configuration, une paire éphémère peut être
 * générée pour le développement et les tests ; ce mode est interdit en
 * production.
 */
public final class JwtKeyLoader {

	private static final Logger log = LoggerFactory.getLogger(JwtKeyLoader.class);

	private static final int RSA_KEY_SIZE = 2048;

	private static final Pattern PEM_HEADER = Pattern.compile("-----BEGIN [^-]+-----");
	private static final Pattern PEM_FOOTER = Pattern.compile("-----END [^-]+-----");
	private static final Pattern WHITESPACE = Pattern.compile("\\s");

	private JwtKeyLoader() {
	}

	public static JwtKeyPair load(JwtProperties properties, boolean allowEphemeral) {
		String privateKey = trimToNull(properties.getPrivateKey());
		String publicKey = trimToNull(properties.getPublicKey());
		String keyId = trimToNull(properties.getKeyId());
		String resolvedKeyId = keyId != null ? keyId : "se-1";

		if (privateKey == null && publicKey == null) {
			if (!allowEphemeral) {
				throw new IllegalStateException(
						"Clés JWT absentes : configurer JWT_PRIVATE_KEY et JWT_PUBLIC_KEY en production.");
			}
			log.warn("Clés JWT non configurées : génération d'une paire RSA éphémère (développement/test uniquement).");
			return generateEphemeral(resolvedKeyId);
		}
		if (privateKey == null || publicKey == null) {
			throw new IllegalStateException(
					"Clés JWT incomplètes : la clé privée et la clé publique doivent être fournies ensemble.");
		}

		return fromPem(readPem(privateKey), readPem(publicKey), resolvedKeyId);
	}

	public static JwtKeyPair generateEphemeral(String keyId) {
		try {
			KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(RSA_KEY_SIZE);
			KeyPair pair = generator.generateKeyPair();
			return new JwtKeyPair((RSAPublicKey) pair.getPublic(), (RSAPrivateKey) pair.getPrivate(), keyId);
		}
		catch (GeneralSecurityException ex) {
			throw new IllegalStateException("Impossible de générer la paire de clés JWT éphémère.", ex);
		}
	}

	public static JwtKeyPair fromPem(String privatePem, String publicPem, String keyId) {
		try {
			byte[] privateDer = Base64.getMimeDecoder().decode(stripPem(privatePem));
			byte[] publicDer = Base64.getMimeDecoder().decode(stripPem(publicPem));
			KeyFactory keyFactory = KeyFactory.getInstance("RSA");
			RSAPrivateKey privateKey = (RSAPrivateKey) keyFactory.generatePrivate(new PKCS8EncodedKeySpec(privateDer));
			RSAPublicKey publicKey = (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(publicDer));
			return new JwtKeyPair(publicKey, privateKey, keyId);
		}
		catch (GeneralSecurityException | IllegalArgumentException ex) {
			throw new IllegalStateException(
					"Clé JWT invalide : fournir une clé privée PEM PKCS#8 et une clé publique PEM X.509.", ex);
		}
	}

	private static String readPem(String value) {
		String trimmed = value.trim();
		if (trimmed.startsWith("-----BEGIN")) {
			return trimmed;
		}
		Path path = Path.of(trimmed);
		if (!Files.isRegularFile(path)) {
			throw new IllegalStateException("Fichier de clé JWT introuvable : " + path);
		}
		try {
			return Files.readString(path, StandardCharsets.US_ASCII);
		}
		catch (IOException ex) {
			throw new IllegalStateException("Fichier de clé JWT illisible : " + path, ex);
		}
	}

	private static String stripPem(String pem) {
		return WHITESPACE.matcher(PEM_FOOTER.matcher(PEM_HEADER.matcher(pem).replaceAll("")).replaceAll("")).replaceAll("");
	}

	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
