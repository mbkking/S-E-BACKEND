// Controleur REST d'authentification : login, refresh, logout et profil utilisateur courant.
package com.ong.se.identity.api;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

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
import com.ong.se.identity.api.dto.SessionView;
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
					description = "Identifiants invalides ou compte indisponible (INVALID_CREDENTIALS) ; "
							+ "mot de passe correct mais code de double authentification absent ou faux (MFA_REQUIRED)"),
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
	@PreAuthorize("hasAuthority('session:revoke_own')")
	@Operation(summary = "Revoquer toutes mes sessions", description = "Revoque toutes les sessions actives de l utilisateur courant, y compris la session appelante.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Sessions revoquees"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Access token absent ou invalide (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit session:revoke_own absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<java.util.Map<String, Integer>>> revokeAll(@AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		int count = authService.revokeAllOwnSessions(principal, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(responseFactory.ok(java.util.Map.of("revokedSessions", count)));
	}

	@GetMapping("/sessions")
	@PreAuthorize("hasAuthority('session:read_own')")
	@Operation(summary = "Lister mes sessions actives", description = "Retourne les sessions actives de l utilisateur courant, "
			+ "sans exposer de jeton ni de secret. La session appelante est marquee current=true.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Sessions actives"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Access token absent, invalide ou session revoquee (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit session:read_own absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<List<SessionView>>> sessions(@AuthenticationPrincipal AuthenticatedUser principal) {
		return ResponseEntity.ok()
				.cacheControl(CacheControl.noStore())
				.body(responseFactory.ok(authService.listOwnSessions(principal)));
	}

	@DeleteMapping("/sessions/{sessionId}")
	@PreAuthorize("hasAuthority('session:revoke_own')")
	@Operation(summary = "Revoquer une de mes sessions", description = "Revoque la session ciblee si elle appartient a l utilisateur courant. "
			+ "Une session inconnue ou appartenant a un autre utilisateur renvoie 404 (anti-IDOR). "
			+ "Revoquer une session deja revoquee est sans effet.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Session revoquee (ou deja revoquee)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Access token absent, invalide ou session revoquee (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit session:revoke_own absent (ACCESS_DENIED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Session inconnue ou etrangere (NOT_FOUND)") })
	public ResponseEntity<ApiResponse<Map<String, Boolean>>> revokeSession(@PathVariable UUID sessionId,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		boolean revoked = authService.revokeOwnSession(principal, sessionId, ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(responseFactory.ok(Map.of("revoked", revoked)));
	}

	@PostMapping("/sessions/revoke-others")
	@PreAuthorize("hasAuthority('session:revoke_own')")
	@Operation(summary = "Revoquer mes autres sessions", description = "Revoque toutes les sessions actives de l utilisateur courant "
			+ "sauf la session appelante.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Sessions revoquees"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Access token absent, invalide ou session revoquee (UNAUTHENTICATED)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "403", description = "Droit session:revoke_own absent (ACCESS_DENIED)") })
	public ResponseEntity<ApiResponse<Map<String, Integer>>> revokeOthers(@AuthenticationPrincipal AuthenticatedUser principal,
			HttpServletRequest http) {
		int count = authService.revokeOtherOwnSessions(principal, ClientInfo.ip(http), ClientInfo.userAgent(http));
		return ResponseEntity.ok().cacheControl(CacheControl.noStore())
				.body(responseFactory.ok(Map.of("revokedSessions", count)));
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

	@PatchMapping("/me")
	@PreAuthorize("isAuthenticated()")
	@Operation(summary = "Modifier mes coordonnées personnelles",
			description = "Met à jour le prénom, le nom et le téléphone de l'utilisateur courant. "
					+ "L'email, le mot de passe et les habilitations ne sont pas modifiables par cet endpoint.")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Profil mis à jour"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Validation des champs en échec (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent ou invalide (UNAUTHENTICATED)") })
	public ResponseEntity<ApiResponse<MeResponse>> updateMe(@Valid @RequestBody com.ong.se.identity.api.dto.UpdateProfileRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		return ResponseEntity.ok()
				.cacheControl(CacheControl.noStore())
				.body(responseFactory.ok(currentUserService.updateProfile(principal, request, ClientInfo.ip(http),
						ClientInfo.userAgent(http))));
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
			case MFA_REQUIRED -> throw new ApiException(ErrorCode.MFA_REQUIRED,
					"Saisissez le code de double authentification (ou un code de secours).");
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
