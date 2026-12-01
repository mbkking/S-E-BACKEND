package com.ong.se.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * E3 — chargement des clés JWT (B-06) : PEM inline, fichier monté hors dépôt,
 * échec explicite en production sans clés. Aucune clé n'est imprimée.
 */
class JwtKeyLoaderTest {

	@TempDir
	Path tempDir;

	@Test
	void generatesAnEphemeralKeyPairForDevelopment() {
		JwtKeyPair pair = JwtKeyLoader.generateEphemeral("dev-1");

		assertNotNull(pair.publicKey());
		assertNotNull(pair.privateKey());
		assertEquals("dev-1", pair.keyId());
		assertEquals(2048, pair.publicKey().getModulus().bitLength());
	}

	@Test
	void loadsAPairFromInlinePem() {
		KeyPair javaPair = generate();
		JwtKeyPair pair = JwtKeyLoader.fromPem(pem("PRIVATE KEY", javaPair.getPrivate().getEncoded()),
				pem("PUBLIC KEY", javaPair.getPublic().getEncoded()), "inline-1");

		assertEquals("inline-1", pair.keyId());
		assertEquals(((RSAPublicKey) javaPair.getPublic()).getModulus(),
				((RSAPublicKey) pair.publicKey()).getModulus());
	}

	@Test
	void loadsAPairFromFilesMountedOutsideTheRepository(@TempDir Path directory) throws Exception {
		KeyPair javaPair = generate();
		Path privatePath = directory.resolve("jwt_private.pem");
		Path publicPath = directory.resolve("jwt_public.pem");
		Files.writeString(privatePath, pem("PRIVATE KEY", javaPair.getPrivate().getEncoded()));
		Files.writeString(publicPath, pem("PUBLIC KEY", javaPair.getPublic().getEncoded()));

		JwtProperties properties = new JwtProperties();
		properties.setPrivateKey(privatePath.toString());
		properties.setPublicKey(publicPath.toString());
		properties.setKeyId("fichier-1");

		JwtKeyPair pair = JwtKeyLoader.load(properties, false);

		assertEquals("fichier-1", pair.keyId());
		assertEquals(((RSAPrivateKey) javaPair.getPrivate()).getFormat(), pair.privateKey().getFormat());
	}

	@Test
	void refusesToStartInProductionWithoutKeys() {
		JwtProperties properties = new JwtProperties();

		IllegalStateException ex = assertThrows(IllegalStateException.class,
				() -> JwtKeyLoader.load(properties, false));
		assertTrue(ex.getMessage().contains("JWT_PRIVATE_KEY"));
	}

	@Test
	void refusesAPairWhenOnlyOneKeyIsProvided() {
		JwtProperties properties = new JwtProperties();
		properties.setPublicKey("-----BEGIN PUBLIC KEY-----\nAAAA\n-----END PUBLIC KEY-----");

		IllegalStateException ex = assertThrows(IllegalStateException.class,
				() -> JwtKeyLoader.load(properties, false));
		assertTrue(ex.getMessage().contains("ensemble"));
	}

	@Test
	void reportsAMissingKeyFileWithoutLeakingItsContent() {
		JwtProperties properties = new JwtProperties();
		properties.setPrivateKey("-----BEGIN PRIVATE KEY-----\nAAAA\n-----END PRIVATE KEY-----");
		properties.setPublicKey(tempDir.resolve("absent.pem").toString());

		IllegalStateException ex = assertThrows(IllegalStateException.class,
				() -> JwtKeyLoader.load(properties, false));
		assertTrue(ex.getMessage().contains("introuvable"));
		assertTrue(!ex.getMessage().contains("AAAA"));
	}

	private static KeyPair generate() {
		try {
			KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
			generator.initialize(2048);
			return generator.generateKeyPair();
		}
		catch (Exception ex) {
			throw new IllegalStateException(ex);
		}
	}

	private static String pem(String type, byte[] der) {
		String base64 = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(der);
		return "-----BEGIN " + type + "-----\n" + base64 + "\n-----END " + type + "-----\n";
	}
}
