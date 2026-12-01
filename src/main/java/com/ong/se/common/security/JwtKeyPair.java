// Classe Java JwtKeyPair du backend S&E.
package com.ong.se.common.security;

import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

public record JwtKeyPair(RSAPublicKey publicKey, RSAPrivateKey privateKey, String keyId) {
}
