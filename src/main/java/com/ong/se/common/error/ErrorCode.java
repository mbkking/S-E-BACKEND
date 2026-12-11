// Classe Java ErrorCode du backend S&E.
package com.ong.se.common.error;

import java.net.URI;

import org.springframework.http.HttpStatus;

public enum ErrorCode {

	VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Requête invalide"),
	BAD_REQUEST(HttpStatus.BAD_REQUEST, "Requête invalide"),
	UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Authentification requise"),
	INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Identifiants invalides"),
	MFA_REQUIRED(HttpStatus.UNAUTHORIZED, "Code de double authentification requis"),
	INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Jeton de rafraîchissement invalide"),
	INVALID_RESET_TOKEN(HttpStatus.UNAUTHORIZED, "Jeton de réinitialisation invalide"),
	ACCESS_DENIED(HttpStatus.FORBIDDEN, "Accès refusé"),
	NOT_FOUND(HttpStatus.NOT_FOUND, "Ressource introuvable"),
	CONFLICT(HttpStatus.CONFLICT, "Conflit"),
	BUDGET_OVERFLOW(HttpStatus.UNPROCESSABLE_ENTITY, "Budget dépassé"),
	UNBALANCED_ENTRY(HttpStatus.UNPROCESSABLE_ENTITY, "Écriture déséquilibrée"),
	PERIOD_CLOSED(HttpStatus.CONFLICT, "Période comptable clôturée"),
	SELF_VALIDATION_FORBIDDEN(HttpStatus.FORBIDDEN, "Validation de sa propre demande interdite"),
	PAYMENT_SEPARATION_REQUIRED(HttpStatus.FORBIDDEN, "L'ordonnateur ne peut pas exécuter le paiement"),
	PETTY_CEILING_EXCEEDED(HttpStatus.UNPROCESSABLE_ENTITY, "Plafond de petite dépense dépassé"),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Méthode non autorisée"),
	NOT_ACCEPTABLE(HttpStatus.NOT_ACCEPTABLE, "Format de réponse non acceptable"),
	PAYLOAD_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "Charge utile trop volumineuse"),
	UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Type de média non pris en charge"),
	TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "Trop de requêtes"),
	SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Service momentanément indisponible"),
	PASSWORD_CHANGE_REQUIRED(HttpStatus.FORBIDDEN, "Changement de mot de passe requis"),
	NOT_IMPLEMENTED(HttpStatus.NOT_IMPLEMENTED, "Fonctionnalité non implémentée"),
	INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Erreur interne");

	private final HttpStatus status;
	private final String title;

	ErrorCode(HttpStatus status, String title) {
		this.status = status;
		this.title = title;
	}

	public HttpStatus status() {
		return status;
	}

	public String title() {
		return title;
	}

	public URI type() {
		return URI.create("https://api.se.ong/problems/" + name().toLowerCase().replace('_', '-'));
	}
}
