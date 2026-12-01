package com.ong.se.common.error;

import java.net.URI;

import org.springframework.http.HttpStatus;

/**
 * Catalogue des codes d'erreur applicatifs du socle.
 * Le code est stable et destiné au client ; le libellé peut évoluer.
 */
public enum ErrorCode {

	VALIDATION_ERROR(HttpStatus.BAD_REQUEST, "Requête invalide"),
	BAD_REQUEST(HttpStatus.BAD_REQUEST, "Requête invalide"),
	UNAUTHENTICATED(HttpStatus.UNAUTHORIZED, "Authentification requise"),
	INVALID_CREDENTIALS(HttpStatus.UNAUTHORIZED, "Identifiants invalides"),
	INVALID_REFRESH_TOKEN(HttpStatus.UNAUTHORIZED, "Jeton de rafraîchissement invalide"),
	INVALID_RESET_TOKEN(HttpStatus.UNAUTHORIZED, "Jeton de réinitialisation invalide"),
	ACCESS_DENIED(HttpStatus.FORBIDDEN, "Accès refusé"),
	NOT_FOUND(HttpStatus.NOT_FOUND, "Ressource introuvable"),
	CONFLICT(HttpStatus.CONFLICT, "Conflit"),
	METHOD_NOT_ALLOWED(HttpStatus.METHOD_NOT_ALLOWED, "Méthode non autorisée"),
	NOT_ACCEPTABLE(HttpStatus.NOT_ACCEPTABLE, "Format de réponse non acceptable"),
	PAYLOAD_TOO_LARGE(HttpStatus.PAYLOAD_TOO_LARGE, "Charge utile trop volumineuse"),
	UNSUPPORTED_MEDIA_TYPE(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Type de média non pris en charge"),
	TOO_MANY_REQUESTS(HttpStatus.TOO_MANY_REQUESTS, "Trop de requêtes"),
	SERVICE_UNAVAILABLE(HttpStatus.SERVICE_UNAVAILABLE, "Service momentanément indisponible"),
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
