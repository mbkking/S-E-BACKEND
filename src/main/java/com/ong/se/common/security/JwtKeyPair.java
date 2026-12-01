package com.ong.se.common.security;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

/**
 * Paire de clés RSA utilisée pour signer et vérifier les access tokens.
 *
 * @param publicKey clé publique X.509
 * @param privateKey clé privée PKCS#8
 * @param keyId identifiant exposé dans l'en-tête {@code kid}
 */
public record JwtKeyPair(RSAPublicKey publicKey, RSAPrivateKey privateKey, String keyId) {
}
