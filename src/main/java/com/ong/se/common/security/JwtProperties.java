package com.ong.se.common.security;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration JWT RS256 (B-06). Les clés sont fournies hors dépôt, soit en
 * PEM inline, soit par chemin de fichier monté. Le {@code kid} identifie la clé
 * utilisée pour signer et facilite la rotation.
 */
@ConfigurationProperties(prefix = "app.security.jwt")
public class JwtProperties {

	/** Issuer attendu dans les jetons (claim {@code iss}). */
	private String issuer = "https://api.se.ong";

	/** Audience attendue dans les jetons (claim {@code aud}). */
	private String audience = "se-api";

	/** Identifiant de clé exposé dans l'en-tête {@code kid}. */
	private String keyId = "se-1";

	/** Durée de vie de l'access token (N-02 : 15 minutes). */
	private Duration accessTokenTtl = Duration.ofMinutes(15);

	/** Tolérance d'horloge à la validation. */
	private Duration clockSkew = Duration.ofSeconds(30);

	/**
	 * Clé privée RSA au format PEM PKCS#8, inline ou chemin de fichier. Vide en
	 * développement : une paire éphémère est générée et un avertissement est émis.
	 */
	private String privateKey;

	/** Clé publique RSA au format PEM X.509, inline ou chemin de fichier. */
	private String publicKey;

	public String getIssuer() {
		return issuer;
	}

	public void setIssuer(String issuer) {
		this.issuer = issuer;
	}

	public String getAudience() {
		return audience;
	}

	public void setAudience(String audience) {
		this.audience = audience;
	}

	public String getKeyId() {
		return keyId;
	}

	public void setKeyId(String keyId) {
		this.keyId = keyId;
	}

	public Duration getAccessTokenTtl() {
		return accessTokenTtl;
	}

	public void setAccessTokenTtl(Duration accessTokenTtl) {
		this.accessTokenTtl = accessTokenTtl;
	}

	public Duration getClockSkew() {
		return clockSkew;
	}

	public void setClockSkew(Duration clockSkew) {
		this.clockSkew = clockSkew;
	}

	public String getPrivateKey() {
		return privateKey;
	}

	public void setPrivateKey(String privateKey) {
		this.privateKey = privateKey;
	}

	public String getPublicKey() {
		return publicKey;
	}

	public void setPublicKey(String publicKey) {
		this.publicKey = publicKey;
	}
}
