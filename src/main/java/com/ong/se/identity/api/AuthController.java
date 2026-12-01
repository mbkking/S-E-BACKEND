package com.ong.se.identity.api;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.TooManyRequestsException;
import com.ong.se.identity.api.dto.LoginRequest;
import com.ong.se.identity.api.dto.RefreshRequest;
import com.ong.se.identity.api.dto.TokenResponse;
import com.ong.se.identity.application.AuthResult;
import com.ong.se.identity.application.AuthService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Endpoints d'authentification du socle (Catalogue p. 5). Le contrôleur ne
 * fait que valider la forme, déléguer au service et traduire l'issue en contrat
 * HTTP : aucune règle métier n'est décidée ici.
 *
 * <p>Les réponses de jeton sont marquées {@code no-store} pour éviter toute
 * mise en cache intermédiaire.</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@Validated
public class AuthController {

	private final AuthService authService;
	private final ApiResponseFactory responseFactory;

	public AuthController(AuthService authService, ApiResponseFactory responseFactory) {
		this.authService = authService;
		this.responseFactory = responseFactory;
	}

	/**
	 * Connexion email/mot de passe. Réponse neutre en cas d'échec : le code
	 * applicatif ne distingue jamais un email inconnu d'un mot de passe
	 * incorrect (Catalogue p. 5 ; cadrage §5.4).
	 */
	@PostMapping("/login")
	public ResponseEntity<ApiResponse<TokenResponse>> login(@Valid @RequestBody LoginRequest request,
			HttpServletRequest http) {
		AuthResult result = authService.login(request, clientIp(http), userAgent(http));
		return toTokenResponse(result, ErrorCode.INVALID_CREDENTIALS);
	}

	/**
	 * Rotation du refresh token. Présenter un jeton déjà utilisé révoque toute la
	 * famille et la session (N-05).
	 */
	@PostMapping("/refresh")
	public ResponseEntity<ApiResponse<TokenResponse>> refresh(@Valid @RequestBody RefreshRequest request,
			HttpServletRequest http) {
		AuthResult result = authService.refresh(request.refreshToken(), clientIp(http), userAgent(http));
		return toTokenResponse(result, ErrorCode.INVALID_REFRESH_TOKEN);
	}

	private ResponseEntity<ApiResponse<TokenResponse>> toTokenResponse(AuthResult result, ErrorCode rejectionCode) {
		return switch (result.status()) {
			case SUCCESS -> ResponseEntity.ok()
					.cacheControl(CacheControl.noStore())
					.header(HttpHeaders.PRAGMA, "no-cache")
					.body(responseFactory.ok(toDto(result.tokens())));
			case RATE_LIMITED -> throw new TooManyRequestsException(
					"Trop de tentatives. Réessayez plus tard.");
			case REJECTED -> throw new ApiException(rejectionCode, rejectionMessage(rejectionCode));
		};
	}

	private static String rejectionMessage(ErrorCode code) {
		return switch (code) {
			case INVALID_REFRESH_TOKEN -> "Jeton de rafraîchissement invalide ou expiré.";
			default -> "Identifiants invalides.";
		};
	}

	private static TokenResponse toDto(AuthResult.TokenBundle bundle) {
		return new TokenResponse(bundle.accessToken(), bundle.refreshToken(), "Bearer", bundle.expiresIn(),
				new TokenResponse.UserSummary(bundle.userId(), bundle.fullName(), bundle.roles()));
	}

	private static String clientIp(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			int comma = forwarded.indexOf(',');
			return truncate((comma > 0 ? forwarded.substring(0, comma) : forwarded).trim(), 45);
		}
		return truncate(request.getRemoteAddr(), 45);
	}

	private static String userAgent(HttpServletRequest request) {
		return truncate(request.getHeader(HttpHeaders.USER_AGENT), 500);
	}

	private static String truncate(String value, int max) {
		if (value == null) {
			return null;
		}
		return value.length() <= max ? value : value.substring(0, max);
	}
}
