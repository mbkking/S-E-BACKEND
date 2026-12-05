// Classe Java JwtAuthenticationFilterTest du backend S&E.
package com.ong.se.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;

class JwtAuthenticationFilterTest {

	private JwtTokenService tokenService;
	private JwtDecoder decoder;
	private JwtAuthenticationFilter filter;

	@BeforeEach
	void setUp() {
		JwtProperties properties = new JwtProperties();
		properties.setIssuer("https://api.test.ong");
		properties.setAudience("se-backend");
		properties.setKeyId("test-key");
		JwtKeyPair keyPair = JwtKeyLoader.generateEphemeral("test-key");
		JwtEncoder encoder = new JwtConfig().jwtEncoder(keyPair);
		decoder = new JwtConfig().jwtDecoder(keyPair, properties);
		tokenService = new JwtTokenService(encoder, keyPair, properties, java.time.Clock.systemUTC());
		filter = new JwtAuthenticationFilter(decoder, new StubPermissionEvaluator(7L, Set.of("reference:read")));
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

		assertNull(new JwtAuthenticationFilter(decoder, new StubPermissionEvaluator(0L, Set.of()))
				.authenticate("Bearer " + expired));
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

		assertNull(new JwtAuthenticationFilter(decoder, new StubPermissionEvaluator(0L, Set.of()))
				.authenticate("Bearer " + wrongIssuer));
	}

	private AuthenticatedUser authenticate(String authorization) throws Exception {
		Authentication authentication = authenticationAfter(filter, authorization);
		return authentication == null ? null : (AuthenticatedUser) authentication.getPrincipal();
	}

	private Authentication authenticationAfter(JwtAuthenticationFilter executed, String authorization)
			throws Exception {
		return authenticationAfter(executed, authorization, "/api/v1/protégé");
	}

	private Authentication authenticationAfter(JwtAuthenticationFilter executed, String authorization, String uri)
			throws Exception {
		SecurityContextHolder.clearContext();
		MockHttpServletRequest request = new MockHttpServletRequest("GET", uri);
		if (authorization != null) {
			request.addHeader("Authorization", authorization);
		}
		executed.doFilter(request, new MockHttpServletResponse(), new MockFilterChain());
		return SecurityContextHolder.getContext().getAuthentication();
	}

	@Test
	void permissionsOfTheSnapshotBecomeTheAuthorities() throws Exception {
		String token = tokenService.issueAccessToken(UUID.randomUUID(), UUID.randomUUID(), 7L);

		Authentication authentication = authenticationAfter(filter, "Bearer " + token);

		assertNotNull(authentication);
		assertEquals(List.of("reference:read"),
				authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
	}

	@Test
	void staleAuthzVersionIsRejected() throws Exception {
		String token = tokenService.issueAccessToken(UUID.randomUUID(), UUID.randomUUID(), 7L);
		JwtAuthenticationFilter newerVersion = new JwtAuthenticationFilter(decoder,
				new StubPermissionEvaluator(8L, Set.of("reference:read")));

		assertNull(authenticationAfter(newerVersion, "Bearer " + token));
	}

	@Test
	void unknownAccountIsRejected() throws Exception {
		String token = tokenService.issueAccessToken(UUID.randomUUID(), UUID.randomUUID(), 7L);
		JwtAuthenticationFilter unknownUser = new JwtAuthenticationFilter(decoder,
				new StubPermissionEvaluator(null, Set.of()));

		assertNull(authenticationAfter(unknownUser, "Bearer " + token));
	}

	@Test
	void revokedSessionIsRejected() throws Exception {
		String token = tokenService.issueAccessToken(UUID.randomUUID(), UUID.randomUUID(), 7L);
		JwtAuthenticationFilter revokedSession = new JwtAuthenticationFilter(decoder,
				new StubPermissionEvaluator(7L, Set.of("reference:read"), false));

		assertNull(authenticationAfter(revokedSession, "Bearer " + token));
	}

	@Test
	void logoutStaysReachableWhenTheSessionIsAlreadyRevoked() throws Exception {
		String token = tokenService.issueAccessToken(UUID.randomUUID(), UUID.randomUUID(), 7L);
		JwtAuthenticationFilter revokedSession = new JwtAuthenticationFilter(decoder,
				new StubPermissionEvaluator(7L, Set.of("reference:read"), false));

		Authentication authentication = authenticationAfter(revokedSession, "Bearer " + token,
				"/api/v1/auth/logout");

		assertNotNull(authentication);
	}

	private static final class StubPermissionEvaluator implements PermissionEvaluator {

		private final Long authzVersion;

		private final Set<String> permissions;

		private final boolean sessionActive;

		private StubPermissionEvaluator(Long authzVersion, Set<String> permissions) {
			this(authzVersion, permissions, true);
		}

		private StubPermissionEvaluator(Long authzVersion, Set<String> permissions, boolean sessionActive) {
			this.authzVersion = authzVersion;
			this.permissions = permissions;
			this.sessionActive = sessionActive;
		}

		@Override
		public AuthorizationSnapshot snapshotOf(UUID userId) {
			return authzVersion == null ? null : new AuthorizationSnapshot(authzVersion, permissions);
		}

		@Override
		public boolean isSessionActive(UUID userId, UUID sessionId) {
			return sessionActive;
		}

		@Override
		public void invalidate(UUID userId) {

		}
	}
}
