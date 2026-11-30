package com.ong.se.common.api;

import java.time.Clock;

import org.springframework.stereotype.Component;

import com.ong.se.common.web.RequestContext;

/**
 * Construit l'enveloppe de réponse en injectant le {@code requestId} courant
 * et l'horodatage serveur UTC.
 */
@Component
public class ApiResponseFactory {

	private final Clock clock;

	public ApiResponseFactory(Clock clock) {
		this.clock = clock;
	}

	public <T> ApiResponse<T> ok(T data) {
		return new ApiResponse<>(data, new ApiResponse.Meta(RequestContext.requestId(), clock.instant()));
	}
}
