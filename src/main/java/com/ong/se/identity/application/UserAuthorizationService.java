// Classe Java UserAuthorizationService du backend S&E.
package com.ong.se.identity.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.ong.se.common.security.AuthorizationSnapshot;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.AuthSessionRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;

@Service
public class UserAuthorizationService implements PermissionEvaluator {

	private static final int MAX_CACHE_ENTRIES = 10_000;

	private final UserRepository userRepository;

	private final UserRoleAssignmentRepository assignmentRepository;

	private final AuthSessionRepository authSessionRepository;

	private final Clock clock;

	private final Duration cacheTtl;

	private final Map<UUID, CacheEntry> cache = new ConcurrentHashMap<>();

	public UserAuthorizationService(UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository,
			AuthSessionRepository authSessionRepository, Clock clock,
			@Value("${app.auth.authz-cache-ttl:PT30S}") Duration cacheTtl) {
		this.userRepository = userRepository;
		this.assignmentRepository = assignmentRepository;
		this.authSessionRepository = authSessionRepository;
		this.clock = clock;
		this.cacheTtl = cacheTtl;
	}

	@Override
	public AuthorizationSnapshot snapshotOf(UUID userId) {
		if (userId == null) {
			return null;
		}
		Instant now = Instant.now();
		CacheEntry cached = cache.get(userId);
		if (cached != null && cached.expiresAt().isAfter(now)) {
			return cached.snapshot();
		}
		AuthorizationSnapshot snapshot = loadFromDatabase(userId);
		if (cacheTtl.isZero() || cacheTtl.isNegative()) {
			return snapshot;
		}
		cache.put(userId, new CacheEntry(snapshot, now.plus(cacheTtl)));
		evictIfTooLarge(now);
		return snapshot;
	}

	@Override
	public boolean isSessionActive(UUID userId, UUID sessionId) {
		if (userId == null || sessionId == null) {
			return false;
		}
		return authSessionRepository.countActiveSession(sessionId, userId, Instant.now(clock)) > 0;
	}

	@Override
	public void invalidate(UUID userId) {
		if (userId != null) {
			cache.remove(userId);
		}
	}

	AuthorizationSnapshot loadFromDatabase(UUID userId) {
		User user = userRepository.findById(userId).orElse(null);
		if (user == null || !user.isActive()) {
			return null;
		}
		List<String> permissions = assignmentRepository.findPermissionCodesByUserId(userId);
		return new AuthorizationSnapshot(user.getAuthzVersion(), new HashSet<>(permissions),
				user.isMustChangePassword());
	}

	private void evictIfTooLarge(Instant now) {
		if (cache.size() <= MAX_CACHE_ENTRIES) {
			return;
		}
		cache.entrySet().removeIf(entry -> !entry.getValue().expiresAt().isAfter(now));
		if (cache.size() > MAX_CACHE_ENTRIES) {
			cache.clear();
		}
	}

	private record CacheEntry(AuthorizationSnapshot snapshot, Instant expiresAt) {
	}
}
