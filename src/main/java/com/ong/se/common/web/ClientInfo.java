// Classe Java ClientInfo du backend S&E.
package com.ong.se.common.web;

import org.springframework.http.HttpHeaders;

import jakarta.servlet.http.HttpServletRequest;

public final class ClientInfo {

	private ClientInfo() {
	}

	public static String ip(HttpServletRequest request) {
		String forwarded = request.getHeader("X-Forwarded-For");
		if (forwarded != null && !forwarded.isBlank()) {
			int comma = forwarded.indexOf(',');
			return truncate((comma > 0 ? forwarded.substring(0, comma) : forwarded).trim(), 45);
		}
		return truncate(request.getRemoteAddr(), 45);
	}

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
