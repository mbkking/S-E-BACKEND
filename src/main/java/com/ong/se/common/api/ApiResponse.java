// Classe Java ApiResponse du backend S&E.
package com.ong.se.common.api;

import java.time.Instant;

public record ApiResponse<T>(T data, Meta meta) {

	public record Meta(String requestId, Instant timestamp) {
	}
}
