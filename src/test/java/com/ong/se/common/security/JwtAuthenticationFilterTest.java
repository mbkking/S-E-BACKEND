package com.ong.se.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

/**
 * E3 — filtre d'authentification JWT : valide la signature RS256, l'issuer,
 * l'audience et l'expiration, puis pose le principal. Un jeton absent ou invalide
 * laisse la requête non authentifiée.
 */
class JwtAuthenticationFilterTest {

	private JwtTokenService tokenService;
	private JwtAuthenticationFilter filter;

	@BeforeEach
	void setUp() {
		JwtProperties properties = new JwtProperties();
		properties.setIssuer("https://api.test.ong");
		properties.setAudience("se-backend");
		properties.setKeyId("test-key");
		JwtKeyPair keyPair = JwtKeyLoader.generateEphemeral("test-key");
		JwtEncoder encoder = new JwtConfig().jwtEncoder(keyPair);
		JwtDecoder decoder = new JwtConfig().jwtDecoder(keyPair, properties);
		tokenService = new JwtTokenService(encoder, keyPair, properties, java.time.Clock.systemUTC());
		filter = new JwtAuthenticationFilter(decoder);
		SecurityContextHolder.clearContext();
	}

	@Test
	void validTokenAuthenticatesThePrincipalWithItsClaims() throws Exception {
		UUID userId = UUID.randomUUID();
		UUID sessionId = UUID.randomUUID();
		String token = tokenService.issueAccessToken(userId, sessionId, 7L);

		AuthenticatedUser principal = authenticate("Bearer " + token);

		assertNotNull(principal);
		assertEquals(userId, principal.userId());
		assertEquals(sessionId, principal.sessionId());
		assertEquals(7L, principal.authzVersion());
	}

	@Test
	void missingAuthorizationHeaderLeavesTheRequestUnauthenticated() throws Exception {
		assertNull(authenticate(null));
	}

	@Test
	void nonBearerSchemeIsIgnored() throws Exception {
		assertNull(authenticate("Basic dXNlcjpwYXNz"));
	}

	@Test
	void malformedTokenIsRejectedWithoutException() throws Exception {
		assertNull(authenticate("Bearer pas-un-jwt"));
	}

	@Test
	void tokenSignedWithAnotherKeyIsRejected() throws Exception {
		JwtProperties other = new JwtProperties();
		other.setIssuer("https://api.test.ong");
		other.setAudience("se-backend");
		other.setKeyId("autre-cle");
		JwtKeyPair otherPair = JwtKeyLoader.generateEphemeral("autre-cle");
		JwtTokenService otherService = new JwtTokenService(new JwtConfig().jwtEncoder(otherPair), otherPair, other,
				java.time.Clock.systemUTC());
		String forged = otherService.issueAccessToken(UUID.randomUUID(), UUID.randomUUID(), 0L);

		assertNull(authenticate("Bearer " + forged));
	}

	@Test
	void expiredTokenIsRejected() throws Exception {
		JwtProperties properties = new JwtProperties();
		properties.setIssuer("https://api.test.ong");
		properties.setAudience("se-backend");
		JwtKeyPair keyPair = JwtKeyLoader.generateEphemeral("test-key");
		JwtEncoder encoder = new JwtConfig().jwtEncoder(keyPair);
		JwtDecoder decoder = new JwtConfig().jwtDecoder(keyPair, properties);

		String expired = encoder.encode(org.springframework.security.oauth2.jwt.JwtEncoderParameters
				.from(org.springframework.security.oauth2.jwt.JwsHeader.with(
								org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256)
						.build(),
						org.springframework.security.oauth2.jwt.JwtClaimsSet.builder()
								.issuer(properties.getIssuer())
								.audience(List.of(properties.getAudience()))
								.subject(UUID.randomUUID().toString())
								.issuedAt(java.time.Instant.now().minusSeconds(3600))
								.expiresAt(java.time.Instant.now().minusSeconds(60))
								.claim("sid", UUID.randomUUID().toString())
								.claim("authz_version", 0L)
								.build()))
				.getTokenValue();

		assertNull(new JwtAuthenticationFilter(decoder).authenticate("Bearer " + expired));
	}

	@Test
	void wrongIssuerIsRejected() throws Exception {
		JwtProperties properties = new JwtProperties();
		properties.setIssuer("https://api.test.ong");
		properties.setAudience("se-backend");
		JwtKeyPair keyPair = JwtKeyLoader.generateEphemeral("test-key");
		JwtEncoder encoder = new JwtConfig().jwtEncoder(keyPair);
		JwtDecoder decoder = new JwtConfig().jwtDecoder(keyPair, properties);

		String wrongIssuer = encoder.encode(org.springframework.security.oauth2.jwt.JwtEncoderParameters
				.from(org.springframework.security.oauth2.jwt.JwsHeader.with(
								org.springframework.security.oauth2.jose.jws.SignatureAlgorithm.RS256)
						.build(),
						org.springframework.security.oauth2.jwt.JwtClaimsSet.builder()
								.issuer("https://attaquant.test")
								.audience(List.of(properties.getAudience()))
								.subject(UUID.randomUUID().toString())
								.issuedAt(java.time.Instant.now())
								.expiresAt(java.time.Instant.now().plusSeconds(300))
								.claim("sid", UUID.randomUUID().toString())
								.claim("authz_version", 0L)
								.build()))
				.getTokenValue();

		assertNull(new JwtAuthenticationFilter(decoder).authenticate("Bearer " + wrongIssuer));
	}

	/** Exécute le filtre et renvoie le principal posé, ou {@code null}. */
	private AuthenticatedUser authenticate(String authorization) throws Exception {
		MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/protégé");
		if (authorization != null) {
			request.addHeader("Authorization", authorization);
		}
		filter.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		return authentication == null ? null : (AuthenticatedUser) authentication.getPrincipal();
	}
}
