// Classe Java JwtAuthenticationFilter du backend S&E.
package com.ong.se.common.security;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

	private static final String BEARER_PREFIX = "Bearer ";

	/**
	 * La déconnexion reste joignable avec un access token dont la session vient
	 * d'être révoquée : le contrat d'API garantit une déconnexion idempotente
	 * (second appel = 200). Toutes les autres routes exigent une session active.
	 */
	private static final String LOGOUT_URI = "/api/v1/auth/logout";

	private final JwtDecoder jwtDecoder;

	private final PermissionEvaluator permissionEvaluator;

	public JwtAuthenticationFilter(JwtDecoder jwtDecoder, PermissionEvaluator permissionEvaluator) {
		this.jwtDecoder = jwtDecoder;
		this.permissionEvaluator = permissionEvaluator;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String authorization = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (authorization != null && authorization.startsWith(BEARER_PREFIX)) {
			String token = authorization.substring(BEARER_PREFIX.length()).trim();
			UsernamePasswordAuthenticationToken authentication = authorize(authenticate(token), request);
			if (authentication != null) {
				SecurityContextHolder.getContext().setAuthentication(authentication);
			}
			else {
				SecurityContextHolder.clearContext();
			}
		}
		filterChain.doFilter(request, response);
	}

	private UsernamePasswordAuthenticationToken authorize(AuthenticatedUser principal, HttpServletRequest request) {
		if (principal == null) {
			return null;
		}
		if (!isSessionCheckExempt(request)) {
			boolean sessionActive;
			try {
				sessionActive = permissionEvaluator.isSessionActive(principal.userId(), principal.sessionId());
			}
			catch (RuntimeException ex) {
				log.warn("Vérification de session indisponible pour l'utilisateur {} : requête refusée",
						principal.userId(), ex);
				return null;
			}
			if (!sessionActive) {
				log.debug("Session absente, révoquée, expirée ou étrangère à l'utilisateur : jeton refusé");
				return null;
			}
		}
		AuthorizationSnapshot snapshot;
		try {
			snapshot = permissionEvaluator.snapshotOf(principal.userId());
		}
		catch (RuntimeException ex) {
			log.warn("Évaluation des permissions indisponible pour l'utilisateur {} : requête refusée",
					principal.userId());
			return null;
		}
		if (snapshot == null) {
			log.debug("Compte inconnu ou inactif : jeton refusé");
			return null;
		}
		if (snapshot.authzVersion() != principal.authzVersion()) {

			log.debug("Version d'autorisation périmée (jeton {} / courant {}) : jeton refusé",
					principal.authzVersion(), snapshot.authzVersion());
			return null;
		}
		List<GrantedAuthority> authorities = snapshot.permissions().stream()
				.map(SimpleGrantedAuthority::new)
				.map(GrantedAuthority.class::cast)
				.toList();
		UsernamePasswordAuthenticationToken authentication = UsernamePasswordAuthenticationToken
				.authenticated(principal, null, authorities);
		authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
		return authentication;
	}

	private boolean isSessionCheckExempt(HttpServletRequest request) {
		return LOGOUT_URI.equals(request.getRequestURI());
	}

	AuthenticatedUser authenticate(String token) {
		try {
			Jwt jwt = jwtDecoder.decode(token);
			UUID userId = UUID.fromString(jwt.getSubject());
			UUID sessionId = parseSessionId(jwt.getClaimAsString("sid"));
			long authzVersion = parseAuthzVersion(jwt.getClaim("authz_version"));
			return new AuthenticatedUser(userId, sessionId, authzVersion);
		}
		catch (JwtException | IllegalArgumentException ex) {
			log.debug("Access token rejeté : {}", ex.getClass().getSimpleName());
			return null;
		}
	}

	private UUID parseSessionId(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		return UUID.fromString(value);
	}

	private long parseAuthzVersion(Object value) {
		if (value instanceof Number number) {
			return number.longValue();
		}
		return 0L;
	}
}
