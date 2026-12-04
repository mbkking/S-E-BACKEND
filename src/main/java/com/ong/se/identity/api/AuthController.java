// Controleur REST d'authentification : login, refresh, logout et profil utilisateur courant.
package com.ong.se.identity.api;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ong.se.common.api.ApiResponse;
import com.ong.se.common.api.ApiResponseFactory;
import com.ong.se.common.error.ApiException;
import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.TooManyRequestsException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.identity.api.dto.LoginRequest;
import com.ong.se.identity.api.dto.MeResponse;
import com.ong.se.identity.api.dto.RefreshRequest;
import com.ong.se.identity.api.dto.TokenResponse;
import com.ong.se.identity.application.AuthResult;
import com.ong.se.identity.application.AuthService;
import com.ong.se.identity.application.CurrentUserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
@Validated
@Tag(name = "Authentification", description = "Connexion, jeton de rafraîchissement, déconnexion et profil courant")
public class AuthController {

	private final AuthService authService;
	private final CurrentUserService currentUserService;
	private final ApiResponseFactory responseFactory;

	public AuthController(AuthService authService, CurrentUserService currentUserService,
			ApiResponseFactory responseFactory) {
		this.authService = authService;
		this.currentUserService = currentUserService;
		this.responseFactory = responseFactory;
	}

	@PostMapping("/login")
	@Operation(summary = "Se connecter", description = "Ouvre une session et émet un access token court (JWT RS256) "
			+ "et un refresh token opaque. Réponse strictement neutre en cas d'échec : aucun indice sur "
			+ "l'existence du compte.", security = {})
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Connexion réussie : jetons et résumé de l'utilisateur"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Validation des champs en échec (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Identifiants invalides ou compte indisponible (INVALID_CREDENTIALS)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "429",
					description = "Fenêtre de débit dépassée (TOO_MANY_REQUESTS)") })
	public ResponseEntity<ApiResponse<TokenResponse>> login(@Valid @RequestBody LoginRequest request,
			HttpServletRequest http) {
		AuthResult result = authService.login(request, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return toTokenResponse(result, ErrorCode.INVALID_CREDENTIALS);
	}

	@PostMapping("/refresh")
	@Operation(summary = "Rafraîchir les jetons", description = "Rotation atomique du refresh token opaque : le jeton "
				+ "présenté ne sert qu'une fois. Sa réutilisation révoque toute la famille et la session.",
			security = {})
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Nouveaux jetons émis"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Jeton inconnu, expiré ou déjà consommé (INVALID_REFRESH_TOKEN)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "429",
					description = "Fenêtre de débit dépassée (TOO_MANY_REQUESTS)") })
	public ResponseEntity<ApiResponse<TokenResponse>> refresh(@Valid @RequestBody RefreshRequest request,
			HttpServletRequest http) {
		AuthResult result = authService.refresh(request.refreshToken(), ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return toTokenResponse(result, ErrorCode.INVALID_REFRESH_TOKEN);
	}

	@PostMapping("/logout")
	@Operation(summary = "Se déconnecter", description = "Révoque la session portée par le jeton d'accès et tous ses "
			+ "refresh tokens. Opération idempotente : un second appel renvoie aussi 200.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Session révoquée (ou déjà révoquée)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)") })
	public ResponseEntity<ApiResponse<Void>> logout(@AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		authService.logout(principal, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok()
				.cacheControl(CacheControl.noStore())
				.header(HttpHeaders.PRAGMA, "no-cache")
				.body(responseFactory.ok(null));
	}


	@PostMapping("/sessions/revoke-all")
	@Operation(summary = "Revoquer toutes mes sessions", description = "Revoque toutes les sessions actives de l utilisateur courant.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Sessions revoquees"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Access token absent ou invalide (UNAUTHENTICATED)") })
	public ResponseEntity<ApiResponse<java.util.Map<String, Integer>>> revokeAll(@AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		int count = authService.revokeAllOwnSessions(principal, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(responseFactory.ok(java.util.Map.of("revokedSessions", count)));
	}
	@GetMapping("/me")
	@Operation(summary = "Obtenir le profil courant", description = "Profil, rôles avec leur périmètre d'affectation "
			+ "et permissions issues des rôles affectés. Aucun secret ni donnée de jeton n'est exposé. "
			+ "Le filtrage contextuel des permissions s'applique à partir de E5.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Profil de l'utilisateur connecté"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)") })
	public ResponseEntity<ApiResponse<MeResponse>> me(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok()
				.cacheControl(CacheControl.noStore())
				.body(responseFactory.ok(currentUserService.me(principal)));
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
}
