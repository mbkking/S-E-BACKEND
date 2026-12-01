package com.ong.se.common.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * E3 — limiteur de débit en mémoire (A-10) : fenêtre glissante, isolation par
 * clé et purgé des entrées expirées.
 */
class InMemoryRateLimiterTest {

	private static final Instant START = Instant.parse("2026-11-30T10:00:00Z");

	private MutableClock clock;

	private InMemoryRateLimiter limiter;

	@BeforeEach
	void setUp() {
		clock = new MutableClock(START);
		limiter = new InMemoryRateLimiter(clock);
	}

	@Test
	void allowsUpToTheConfiguredLimitThenRejects() {
		Duration window = Duration.ofMinutes(5);
		for (int i = 0; i < 3; i++) {
			assertTrue(limiter.tryAcquire("login:a", 3, window), "appel " + i + " devrait passer");
		}
		assertFalse(limiter.tryAcquire("login:a", 3, window), "4e appel devrait être rejeté");
	}

	@Test
	void isolatesKeysFromEachOther() {
		Duration window = Duration.ofMinutes(5);
		assertTrue(limiter.tryAcquire("login:a", 1, window));
		assertFalse(limiter.tryAcquire("login:a", 1, window));
		assertTrue(limiter.tryAcquire("login:b", 1, window), "une autre clé a son propre budget");
	}

	@Test
	void resetsTheBudgetWhenTheWindowElapses() {
		Duration window = Duration.ofMinutes(5);
		assertTrue(limiter.tryAcquire("login:a", 1, window));
		assertFalse(limiter.tryAcquire("login:a", 1, window));

		clock.advance(Duration.ofMinutes(5));

		assertTrue(limiter.tryAcquire("login:a", 1, window), "la fenêtre expirée rouvre le budget");
	}

	@Test
	void rejectsEverythingWhenTheLimitIsZero() {
		assertFalse(limiter.tryAcquire("login:a", 0, Duration.ofMinutes(1)));
	}

	@Test
	void fallsBackToOneMinuteWhenTheWindowIsMissing() {
		assertTrue(limiter.tryAcquire("login:a", 1, null), "fenêtre absente : repli sur 1 minute");
		assertFalse(limiter.tryAcquire("login:a", 1, Duration.ZERO),
				"fenêtre nulle : repli sur 1 minute, budget déjà consommé");
	}

	@Test
	void countsConcurrentStyleCallsInOrder() {
		Duration window = Duration.ofSeconds(10);
		assertEquals(true, limiter.tryAcquire("k", 2, window));
		assertEquals(true, limiter.tryAcquire("k", 2, window));
		assertEquals(false, limiter.tryAcquire("k", 2, window));
	}

	private static final class MutableClock extends Clock {

		private Instant now;

		private MutableClock(Instant now) {
			this.now = now;
		}

		private void advance(Duration duration) {
			now = now.plus(duration);
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return now;
		}
	}
}
