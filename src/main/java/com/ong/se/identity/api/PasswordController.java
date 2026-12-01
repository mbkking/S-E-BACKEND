package com.ong.se.identity.api;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.web.ClientInfo;
import com.ong.se.identity.api.dto.ChangePasswordRequest;
import com.ong.se.identity.api.dto.ForgotPasswordRequest;
import com.ong.se.identity.api.dto.ResetPasswordRequest;
import com.ong.se.identity.application.PasswordResult;
import com.ong.se.identity.application.PasswordService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

/**
 * Cycle de vie du mot de passe (Catalogue p. 5, A-04 à A-06) : le contrôleur
 * valide la forme, délègue au service et traduit l'issue en contrat HTTP.
 *
 * <p>Réponses de jeton et de flux d'identité marquées {@code no-store} pour
 * éviter toute mise en cache intermédiaire.</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@Validated
@Tag(name = "Mot de passe", description = "Récupération, réinitialisation et changement du mot de passe")
public class PasswordController {

	private final PasswordService passwordService;
	private final ApiResponseFactory responseFactory;

	public PasswordController(PasswordService passwordService, ApiResponseFactory responseFactory) {
		this.passwordService = passwordService;
		this.responseFactory = responseFactory;
	}

	/**
	 * Demande de récupération. Réponse <strong>toujours identique</strong> pour un
	 * compte connu ou inconnu (A-04) : ni le corps ni le code ne révèlent
	 * l'existence du compte.
	 */
	@PostMapping("/forgot-password")
	@Operation(summary = "Demander la récupération du mot de passe", description = "Réponse toujours identique pour un "
			+ "compte connu ou inconnu. Le jeton de réinitialisation est haché en base et livré hors bande par "
			+ "email (durée de vie N-02). Sans canal d'email configuré : 503 avant toute lecture de base.",
			security = {})
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Réponse neutre, quels que soient le résultat et le compte"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Adresse email invalide (VALIDATION_ERROR)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "429",
					description = "Fenêtre de débit dépassée (TOO_MANY_REQUESTS)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "503",
					description = "Aucun canal d'email configuré (SERVICE_UNAVAILABLE)") })
	public ResponseEntity<ApiResponse<Void>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request,
			HttpServletRequest http) {
		PasswordResult result = passwordService.forgotPassword(request.email(), ClientInfo.ip(http),
				ClientInfo.userAgent(http));
		return toResponse(result, ErrorCode.INVALID_RESET_TOKEN);
	}

	/**
	 * Réinitialisation par jeton usage unique. Un jeton inconnu, expiré ou déjà
	 * consommé renvoie exactement le même 401 (A-05).
	 */
	@PostMapping("/reset-password")
	@Operation(summary = "Réinitialiser le mot de passe", description = "Jeton usage unique (haché SHA-256) validé puis "
			+ "politique N-01 appliquée. Toutes les sessions de l'utilisateur sont révoquées (N-03).",
			security = {})
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Mot de passe remplacé, sessions révoquées"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Nouveau mot de passe non conforme (VALIDATION_ERROR, champ newPassword)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Jeton inconnu, expiré ou déjà utilisé (INVALID_RESET_TOKEN)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "429",
					description = "Fenêtre de débit dépassée (TOO_MANY_REQUESTS)") })
	public ResponseEntity<ApiResponse<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request,
			HttpServletRequest http) {
		PasswordResult result = passwordService.resetPassword(request.token(), request.newPassword(),
				ClientInfo.ip(http), ClientInfo.userAgent(http));
		return toResponse(result, ErrorCode.INVALID_RESET_TOKEN);
	}

	/**
	 * Changement par l'utilisateur connecté : ancien mot de passe exigé, toutes
	 * les autres sessions révoquées (A-06, N-03).
	 */
	@PostMapping("/change-password")
	@Operation(summary = "Changer son mot de passe", description = "Ancien mot de passe exigé. Toutes les autres "
			+ "sessions sont révoquées, la session courante est conservée (N-03).")
	@io.swagger.v3.oas.annotations.responses.ApiResponses({
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200",
					description = "Mot de passe changé"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400",
					description = "Nouveau mot de passe non conforme (VALIDATION_ERROR, champ newPassword)"),
			@io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401",
					description = "Access token absent/invalid ou ancien mot de passe erroné "
							+ "(UNAUTHENTICATED / INVALID_CREDENTIALS)") })
	public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request,
			@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest http) {
		PasswordResult result = passwordService.changePassword(principal.userId(), principal.sessionId(),
				request.currentPassword(), request.newPassword(), ClientInfo.ip(http), ClientInfo.userAgent(http));
		return toResponse(result, ErrorCode.INVALID_CREDENTIALS);
	}

	private ResponseEntity<ApiResponse<Void>> toResponse(PasswordResult result, ErrorCode rejectionCode) {
		return switch (result.status()) {
			case SUCCESS -> ResponseEntity.ok()
					.cacheControl(CacheControl.noStore())
					.body(responseFactory.ok(null));
			case RATE_LIMITED -> throw new TooManyRequestsException("Trop de tentatives. Réessayez plus tard.");
			case MAIL_UNAVAILABLE -> throw new ApiException(ErrorCode.SERVICE_UNAVAILABLE,
					"Service de récupération indisponible.");
			case REJECTED -> throw new ApiException(rejectionCode, rejectionMessage(rejectionCode));
		};
	}

	private static String rejectionMessage(ErrorCode code) {
		return switch (code) {
			case INVALID_RESET_TOKEN -> "Jeton de réinitialisation invalide ou expiré.";
			default -> "Identifiants invalides.";
		};
	}
}
