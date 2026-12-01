// Classe Java ApiResponseFactory du backend S&E.
package com.ong.se.common.api;

import java.time.Clock;

import org.springframework.stereotype.Component;

import com.ong.se.common.web.RequestContext;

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
