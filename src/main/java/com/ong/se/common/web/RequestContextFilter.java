package com.ong.se.common.web;

import java.io.IOException;
import java.util.UUID;
import java.util.regex.Pattern;

import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Génère un {@code requestId} par requête, accepte un {@code X-Correlation-Id}
 * externe sûr, propage les deux valeurs dans le MDC et les en-têtes de réponse.
 */
@Component("apiRequestContextFilter")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestContextFilter extends OncePerRequestFilter {

	public static final String REQUEST_ID_HEADER = "X-Request-Id";
	public static final String CORRELATION_ID_HEADER = "X-Correlation-Id";

	private static final Pattern SAFE_CORRELATION_ID = Pattern.compile("[A-Za-z0-9._-]{1,128}");

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String requestId = UUID.randomUUID().toString();
		String correlationId = resolveCorrelationId(request.getHeader(CORRELATION_ID_HEADER));

		RequestContext.set(new RequestContext.Context(requestId, correlationId));
		MDC.put("requestId", requestId);
		MDC.put("correlationId", correlationId);
		response.setHeader(REQUEST_ID_HEADER, requestId);
		response.setHeader(CORRELATION_ID_HEADER, correlationId);

		try {
			filterChain.doFilter(request, response);
		}
		finally {
			MDC.remove("requestId");
			MDC.remove("correlationId");
			RequestContext.clear();
		}
	}

	private String resolveCorrelationId(String candidate) {
		if (candidate != null && SAFE_CORRELATION_ID.matcher(candidate).matches()) {
			return candidate;
		}
		return UUID.randomUUID().toString();
	}
}
