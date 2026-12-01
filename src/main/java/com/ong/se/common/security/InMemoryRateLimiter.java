package com.ong.se.common.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

/**
 * Limiteur de débit en mémoire à fenêtre fixe (décision A-10 : mémoire ou
 * Redis pour le MVP). Il protège une instance ; en déploiement multi-instances,
 * un limiteur partagé (Redis) devra le remplacer. Les clés expirées sont
 * purgées opportunistement pour borner la mémoire.
 */
@Component
public class InMemoryRateLimiter {

	private static final int CLEANUP_THRESHOLD = 10_000;

	private final Clock clock;

	private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();

	public InMemoryRateLimiter(Clock clock) {
		this.clock = clock;
	}

	/**
	 * @return {@code true} si l'appel est autorisé, {@code false} si la limite est
	 * dépassée pour la fenêtre courante.
	 */
	public boolean tryAcquire(String key, int maxAttempts, Duration window) {
		if (maxAttempts <= 0) {
			return false;
		}
		Duration effectiveWindow = window == null || window.isZero() || window.isNegative()
				? Duration.ofMinutes(1)
				: window;
		Instant now = clock.instant();
		Window updated = windows.compute(key, (ignored, current) -> {
			if (current == null || !now.isBefore(current.resetAt())) {
				return new Window(now.plus(effectiveWindow), 1);
			}
			return new Window(current.resetAt(), current.count() + 1);
		});
		if (windows.size() > CLEANUP_THRESHOLD) {
			cleanup(now);
		}
		return updated.count() <= maxAttempts;
	}

	private void cleanup(Instant now) {
		windows.entrySet().removeIf(entry -> !now.isBefore(entry.getValue().resetAt()));
	}

	private record Window(Instant resetAt, int count) {
	}
}
