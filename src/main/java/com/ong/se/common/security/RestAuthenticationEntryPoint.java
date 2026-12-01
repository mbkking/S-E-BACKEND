// Classe Java RestAuthenticationEntryPoint du backend S&E.
package com.ong.se.common.security;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import com.ong.se.common.error.ErrorCode;
import com.ong.se.common.error.ProblemDetailsWriter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private final ProblemDetailsWriter problemDetailsWriter;

	public RestAuthenticationEntryPoint(ProblemDetailsWriter problemDetailsWriter) {
		this.problemDetailsWriter = problemDetailsWriter;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authException) throws IOException {
		problemDetailsWriter.write(response, ErrorCode.UNAUTHENTICATED,
				"Authentification requise ou jeton invalide.");
	}
}
