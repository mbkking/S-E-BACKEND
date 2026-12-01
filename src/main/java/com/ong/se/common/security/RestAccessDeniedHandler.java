// Classe Java RestAccessDeniedHandler du backend S&E.
package com.ong.se.common.security;

import java.io.IOException;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.ProblemDetailsWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

	private final ProblemDetailsWriter problemDetailsWriter;

	public RestAccessDeniedHandler(ProblemDetailsWriter problemDetailsWriter) {
		this.problemDetailsWriter = problemDetailsWriter;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException {
		problemDetailsWriter.write(response, ErrorCode.ACCESS_DENIED, "Accès refusé.");
	}
}
