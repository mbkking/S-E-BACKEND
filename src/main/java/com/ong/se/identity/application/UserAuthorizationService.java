package com.ong.se.identity.application;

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
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;

/**
 * Évaluation des permissions effectives (E5, N-06) : instantané
 * {@code authz_version + permissions} calculé côté serveur et mis en cache
 * pour une courte durée configurable ({@code app.auth.authz-cache-ttl}).
 *
 * <p>Refus par défaut : utilisateur inconnu ou inactif ⇒ {@code null} (la
 * chaîne de sécurité traite cela comme une authentification refusée). Les
 * permissions sont l'union de celles des rôles des affectations ; le filtrage
 * par ressource se fait ensuite au cas par cas (permissions via
 * {@code @PreAuthorize}, périmètre via {@link PerimeterScopeGuard}).</p>
 *
 * <p>Toute écriture d'incrément de {@code authz_version} (affectation de rôle,
 * permission, activation de compte) doit appeler {@link #invalidate} pour que
 * les jetons émis deviennent immédiatement périmés.</p>
 */
@Service
public class UserAuthorizationService implements PermissionEvaluator {

	/** Garde-fou mémoire : au-delà, purge des entrées expirées puis à vide. */
	private static final int MAX_CACHE_ENTRIES = 10_000;

	private final UserRepository userRepository;

	private final UserRoleAssignmentRepository assignmentRepository;

	private final Duration cacheTtl;

	private final Map<UUID, CacheEntry> cache = new ConcurrentHashMap<>();

	public UserAuthorizationService(UserRepository userRepository, UserRoleAssignmentRepository assignmentRepository,
			@Value("${app.auth.authz-cache-ttl:PT30S}") Duration cacheTtl) {
		this.userRepository = userRepository;
		this.assignmentRepository = assignmentRepository;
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
	public void invalidate(UUID userId) {
		if (userId != null) {
			cache.remove(userId);
		}
	}

	/** Lecture directe (sans cache) — réservée aux tests d'invalidation. */
	AuthorizationSnapshot loadFromDatabase(UUID userId) {
		User user = userRepository.findById(userId).orElse(null);
		if (user == null || !user.isActive()) {
			return null;
		}
		List<String> permissions = assignmentRepository.findPermissionCodesByUserId(userId);
		return new AuthorizationSnapshot(user.getAuthzVersion(), new HashSet<>(permissions));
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

	/** Entrée de cache : instantané (éventuellement {@code null} pour un compte inconnu) et expiration. */
	private record CacheEntry(AuthorizationSnapshot snapshot, Instant expiresAt) {
	}
}
