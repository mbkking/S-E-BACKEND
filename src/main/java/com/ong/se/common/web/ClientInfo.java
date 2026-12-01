package com.ong.se.common.web;

import org.springframework.http.HttpHeaders;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Contexte client extrait de la requête pour l'audit et le rate limiting.
 *
 * <p>{@code X-Forwarded-For} n'est pris en compte que pour sa première valeur
 * (client réel) : cette en-tête ne doit être cru que derrière un proxy de
 * confiance qui le réécrit — à activer uniquement dans ce cas.</p>
 */
public final class ClientInfo {

	private ClientInfo() {
	}

	/** @return l'adresse IP du client, tronquée à la taille d'une colonne IPv6 */
	public static String ip(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			int comma = forwarded.indexOf(',');
			return truncate((comma > 0 ? forwarded.substring(0, comma) : forwarded).trim(), 45);
		}
		return truncate(request.getRemoteAddr(), 45);
	}

	/** @return le user-agent, tronqué à la taille de colonne */
	public static String userAgent(HttpServletRequest request) {
		return truncate(request.getHeader(HttpHeaders.USER_AGENT), 500);
	}

	private static String truncate(String value, int max) {
		if (value == null) {
			return null;
		}
		return value.length() <= max ? value : value.substring(0, max);
	}
}
