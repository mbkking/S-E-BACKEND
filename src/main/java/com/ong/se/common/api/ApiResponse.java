package com.ong.se.common.api;

import java.time.Instant;

/**
 * Enveloppe de réponse commune : {@code data} + {@code meta}.
 *
 * @param <T> type de la charge utile
 */
public record ApiResponse<T>(T data, Meta meta) {

	public record Meta(String requestId, Instant timestamp) {
	}
}
