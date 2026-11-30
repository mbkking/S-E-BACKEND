package com.ong.se.common.error;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletResponse;
import tools.jackson.databind.ObjectMapper;

/**
 * Écrit une réponse {@code application/problem+json} depuis un filtre de sécurité,
 * où les {@code ResponseEntity} ne sont pas disponibles.
 */
@Component
public class ProblemDetailsWriter {

	private final ProblemDetailsFactory factory;
	private final ObjectMapper objectMapper;

	public ProblemDetailsWriter(ProblemDetailsFactory factory, ObjectMapper objectMapper) {
		this.factory = factory;
		this.objectMapper = objectMapper;
	}

	public void write(HttpServletResponse response, ErrorCode errorCode, String detail) throws IOException {
		ProblemDetail problem = factory.create(errorCode, detail, null);
		response.setStatus(errorCode.status().value());
		response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
		response.setCharacterEncoding(StandardCharsets.UTF_8.name());
		objectMapper.writeValue(response.getOutputStream(), problem);
		response.flushBuffer();
	}
}
