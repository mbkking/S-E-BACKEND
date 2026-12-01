package com.ong.se.common.security;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Émet les access tokens JWT RS256. Le jeton porte uniquement l'identité
 * technique ({@code sub}, {@code sid}, {@code authz_version}) ; les permissions
 * effectives seront résolues côté serveur en E5 (N-06).
 */
@Service
public class JwtTokenService {

	private final JwtEncoder encoder;
	private final JwtKeyPair keyPair;
	private final JwtProperties properties;
	private final Clock clock;

	public JwtTokenService(JwtEncoder encoder, JwtKeyPair keyPair, JwtProperties properties, Clock clock) {
		this.encoder = encoder;
		this.keyPair = keyPair;
		this.properties = properties;
		this.clock = clock;
	}

	public String issueAccessToken(UUID userId, UUID sessionId, long authzVersion) {
		Instant now = clock.instant();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(properties.getIssuer())
				.audience(List.of(properties.getAudience()))
				.subject(userId.toString())
				.issuedAt(now)
				.expiresAt(now.plus(properties.getAccessTokenTtl()))
				.id(UUID.randomUUID().toString())
				.claim("sid", sessionId.toString())
				.claim("authz_version", authzVersion)
				.build();
		JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
				.keyId(keyPair.keyId())
				.type("JWT")
				.build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public long accessTokenExpiresInSeconds() {
		return properties.getAccessTokenTtl().toSeconds();
	}

	public String keyId() {
		return keyPair.keyId();
	}
}
