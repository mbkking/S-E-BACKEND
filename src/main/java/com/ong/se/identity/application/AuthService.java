// Classe Java AuthService du backend S&E.
package com.ong.se.identity.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.common.security.InMemoryRateLimiter;
import com.ong.se.common.security.JwtTokenService;
import com.ong.se.identity.api.dto.LoginRequest;
import com.ong.se.identity.api.dto.SessionView;
import com.ong.se.identity.domain.AuthSession;
import com.ong.se.identity.domain.LoginAttempt;
import com.ong.se.identity.domain.RefreshToken;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.persistence.AuthSessionRepository;
import com.ong.se.identity.infrastructure.persistence.LoginAttemptRepository;
import com.ong.se.identity.infrastructure.persistence.RefreshTokenRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;
import com.ong.se.identity.infrastructure.persistence.UserRoleAssignmentRepository;

@Service
public class AuthService {

	private static final Logger log = LoggerFactory.getLogger(AuthService.class);

	public static final String ACTION_LOGIN_SUCCESS = "AUTH_LOGIN_SUCCESS";
	public static final String ACTION_LOGIN_FAILED = "AUTH_LOGIN_FAILED";
	public static final String ACTION_REFRESH_ROTATED = "AUTH_REFRESH_ROTATED";
	public static final String ACTION_REFRESH_REJECTED = "AUTH_REFRESH_REJECTED";
	public static final String ACTION_REFRESH_REUSE_DETECTED = "AUTH_REFRESH_REUSE_DETECTED";
	public static final String ACTION_LOGOUT = "AUTH_LOGOUT";
	public static final String ACTION_SESSION_REVOKED = "AUTH_SESSION_REVOKED";

	private static final String ENTITY_USER = "USER";
	private static final String ENTITY_SESSION = "AUTH_SESSION";

	private static final String REASON_UNKNOWN_USER = "UNKNOWN_USER";
	private static final String REASON_ACCOUNT_DISABLED = "ACCOUNT_DISABLED";
	private static final String REASON_ACCOUNT_LOCKED = "ACCOUNT_LOCKED";
	private static final String REASON_INVALID_PASSWORD = "INVALID_PASSWORD";
	private static final String REASON_TOKEN_UNKNOWN = "TOKEN_UNKNOWN";
	private static final String REASON_TOKEN_EXPIRED = "TOKEN_EXPIRED";
	private static final String REASON_TOKEN_REVOKED = "TOKEN_REVOKED";
	private static final String REASON_SESSION_REVOKED = "SESSION_REVOKED";
	private static final String REASON_REUSE_DETECTED = "REUSE_DETECTED";
	private static final String REASON_ALREADY_REVOKED = "ALREADY_REVOKED";
	private static final String REASON_SESSION_UNKNOWN = "SESSION_UNKNOWN";
	private static final String REASON_LOGOUT = "LOGOUT";
	private static final String REASON_USER_REVOKED = "USER_REVOKED";

	private final UserRepository userRepository;
	private final AuthSessionRepository authSessionRepository;
	private final RefreshTokenRepository refreshTokenRepository;
	private final LoginAttemptRepository loginAttemptRepository;
	private final UserRoleAssignmentRepository assignmentRepository;
	private final PasswordEncoder passwordEncoder;
	private final JwtTokenService jwtTokenService;
	private final TokenHasher tokenHasher;
	private final AuditService auditService;
	private final InMemoryRateLimiter rateLimiter;
	private final AuthProperties properties;
	private final Clock clock;
	private final MfaService mfaService;

	private final String dummyPasswordHash;

	public AuthService(UserRepository userRepository, AuthSessionRepository authSessionRepository,
			RefreshTokenRepository refreshTokenRepository, LoginAttemptRepository loginAttemptRepository,
			UserRoleAssignmentRepository assignmentRepository, PasswordEncoder passwordEncoder,
			JwtTokenService jwtTokenService, TokenHasher tokenHasher, AuditService auditService,
			InMemoryRateLimiter rateLimiter, AuthProperties properties, Clock clock, MfaService mfaService) {
		this.userRepository = userRepository;
		this.authSessionRepository = authSessionRepository;
		this.refreshTokenRepository = refreshTokenRepository;
		this.loginAttemptRepository = loginAttemptRepository;
		this.assignmentRepository = assignmentRepository;
		this.passwordEncoder = passwordEncoder;
		this.jwtTokenService = jwtTokenService;
		this.tokenHasher = tokenHasher;
		this.auditService = auditService;
		this.rateLimiter = rateLimiter;
		this.properties = properties;
		this.clock = clock;
		this.mfaService = mfaService;
		this.dummyPasswordHash = passwordEncoder.encode(UUID.randomUUID().toString());
	}

	@Transactional
	public AuthResult login(LoginRequest request, String ip, String userAgent) {
		String email = normalizeEmail(request.email());
		String identifierHash = tokenHasher.sha256Hex(email);
		AuthProperties.RateLimit limit = properties.getLogin();
		if (!rateLimiter.tryAcquire("login:" + identifierHash + "|" + ip, limit.getMaxAttempts(), limit.getWindow())) {
			log.warn("Rate limiting login dépassé [requestId={}]", com.ong.se.common.web.RequestContext.requestId());
			return AuthResult.rateLimited();
		}

		Instant now = clock.instant();
		User user = userRepository.findByEmailForUpdate(email).orElse(null);

		if (user == null) {

			passwordEncoder.matches(request.password(), dummyPasswordHash);
			recordAttempt(null, identifierHash, ip, userAgent, false, REASON_UNKNOWN_USER);
			auditService.record(AuditService.ACTOR_ANONYMOUS, null, ACTION_LOGIN_FAILED,
					AuditService.OUTCOME_FAILURE, REASON_UNKNOWN_USER, null, null, ip, userAgent);
			return AuthResult.rejected();
		}

		if (!user.isActive()) {
			rejectLogin(user, identifierHash, ip, userAgent, now, REASON_ACCOUNT_DISABLED);
			return AuthResult.rejected();
		}

		Instant lockedUntil = user.getLockedUntil();
		if (lockedUntil != null) {
			if (lockedUntil.isAfter(now)) {
				rejectLogin(user, identifierHash, ip, userAgent, now, REASON_ACCOUNT_LOCKED);
				return AuthResult.rejected();
			}

			user.setLockedUntil(null);
			user.setFailedLoginAttempts(0);
		}

		if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
			int attempts = user.getFailedLoginAttempts() + 1;
			user.setFailedLoginAttempts(attempts);
			if (attempts >= properties.getMaxFailedAttempts()) {
				user.setLockedUntil(now.plus(properties.getLockDuration()));
				log.warn("Compte verrouillé temporairement [userId={}]", user.getId());
			}
			userRepository.save(user);
			recordAttempt(user, identifierHash, ip, userAgent, false, REASON_INVALID_PASSWORD);
			auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_LOGIN_FAILED,
					AuditService.OUTCOME_FAILURE, REASON_INVALID_PASSWORD, ENTITY_USER, user.getId().toString(),
					ip, userAgent);
			return AuthResult.rejected();
		}

		java.util.List<String> rolesForMfa = assignmentRepository.findRoleCodesByUserId(user.getId());
		boolean mfaEnabled = mfaService.isEnabled(user.getId());
		boolean adminRole = rolesForMfa.contains("ADMIN");
		if (adminRole && !mfaEnabled && properties.isMfaAdminRequired()) {
			recordAttempt(user, identifierHash, ip, userAgent, false, "MFA_SETUP_REQUIRED");
			auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_LOGIN_FAILED, AuditService.OUTCOME_FAILURE, "MFA_SETUP_REQUIRED", ENTITY_USER, user.getId().toString(), ip, userAgent);
			throw new com.ong.se.common.error.ApiException(com.ong.se.common.error.ErrorCode.ACCESS_DENIED, "MFA obligatoire pour le role ADMIN. Configurez MFA.");
		}
		if (mfaEnabled) {
			boolean codeMissing = request.mfaCode() == null || request.mfaCode().isBlank();
			if (codeMissing || !mfaService.verifyCodeOrRecovery(user.getId(), request.mfaCode())) {
				// Un code faux compte comme un echec de connexion : pas d'essai exhaustif des codes.
				if (!codeMissing) {
					int attempts = user.getFailedLoginAttempts() + 1;
					user.setFailedLoginAttempts(attempts);
					if (attempts >= properties.getMaxFailedAttempts()) {
						user.setLockedUntil(now.plus(properties.getLockDuration()));
					}
					userRepository.save(user);
				}
				String reason = codeMissing ? "MFA_REQUIRED" : "MFA_INVALID";
				recordAttempt(user, identifierHash, ip, userAgent, false, reason);
				auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_LOGIN_FAILED, AuditService.OUTCOME_FAILURE, reason, ENTITY_USER, user.getId().toString(), ip, userAgent);
				// B50 : signale au client qu'il doit demander le code (mot de passe deja verifie).
				return AuthResult.mfaRequired();
			}
		}
		return openSession(user, request, identifierHash, ip, userAgent, now);
	}

	@Transactional
	public AuthResult refresh(String presentedToken, String ip, String userAgent) {
		AuthProperties.RateLimit limit = properties.getRefresh();
		String tokenHash = tokenHasher.sha256Hex(presentedToken);
		if (!rateLimiter.tryAcquire("refresh:" + tokenHash + "|" + ip, limit.getMaxAttempts(), limit.getWindow())) {
			log.warn("Rate limiting refresh dépassé [requestId={}]", com.ong.se.common.web.RequestContext.requestId());
			return AuthResult.rateLimited();
		}

		Instant now = clock.instant();

		RefreshToken current = refreshTokenRepository.findByTokenHashForUpdate(tokenHash).orElse(null);
		if (current == null) {
			auditService.record(AuditService.ACTOR_ANONYMOUS, null, ACTION_REFRESH_REJECTED,
					AuditService.OUTCOME_FAILURE, REASON_TOKEN_UNKNOWN, null, null, ip, userAgent);
			return AuthResult.rejected();
		}

		User user = current.getUser();
		AuthSession session = current.getSession();

		if (current.getUsedAt() != null) {
			return detectReuse(current, session, ip, userAgent, now);
		}
		if (current.getRevokedAt() != null || !current.getExpiresAt().isAfter(now)) {
			String reason = current.getRevokedAt() != null ? REASON_TOKEN_REVOKED : REASON_TOKEN_EXPIRED;
			auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_REFRESH_REJECTED,
					AuditService.OUTCOME_FAILURE, reason, ENTITY_SESSION, session.getId().toString(), ip, userAgent);
			return AuthResult.rejected();
		}
		if (session.getRevokedAt() != null) {
			auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_REFRESH_REJECTED,
					AuditService.OUTCOME_FAILURE, REASON_SESSION_REVOKED, ENTITY_SESSION, session.getId().toString(),
					ip, userAgent);
			return AuthResult.rejected();
		}
		if (!user.isActive()) {
			auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_REFRESH_REJECTED,
					AuditService.OUTCOME_FAILURE, REASON_ACCOUNT_DISABLED, ENTITY_USER, user.getId().toString(),
					ip, userAgent);
			return AuthResult.rejected();
		}

		return rotate(current, session, user, ip, userAgent, now);
	}

	@Transactional
	public void logout(AuthenticatedUser principal, String ip, String userAgent) {
		UUID sessionId = principal == null ? null : principal.sessionId();
		AuthSession session = sessionId == null ? null : authSessionRepository.findById(sessionId).orElse(null);
		if (session == null || (principal.userId() != null && !session.getUser().getId().equals(principal.userId()))) {
			auditService.record(AuditService.ACTOR_ANONYMOUS, null, ACTION_LOGOUT, AuditService.OUTCOME_FAILURE,
					REASON_SESSION_UNKNOWN, ENTITY_SESSION, sessionId == null ? null : sessionId.toString(), ip,
					userAgent);
			return;
		}

		Instant now = clock.instant();
		if (session.getRevokedAt() != null) {
			auditService.record(AuditService.ACTOR_USER, session.getUser().getId(), ACTION_LOGOUT,
					AuditService.OUTCOME_SUCCESS, REASON_ALREADY_REVOKED, ENTITY_SESSION,
					session.getId().toString(), ip, userAgent);
			return;
		}

		session.setRevokedAt(now);
		session.setRevokedReason(REASON_LOGOUT);
		authSessionRepository.save(session);
		for (RefreshToken refreshToken : refreshTokenRepository.findBySessionId(session.getId())) {
			if (refreshToken.getRevokedAt() == null) {
				refreshToken.setRevokedAt(now);
				refreshTokenRepository.save(refreshToken);
			}
		}
		auditService.record(AuditService.ACTOR_USER, session.getUser().getId(), ACTION_LOGOUT,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_SESSION, session.getId().toString(), ip, userAgent);
	}


	@Transactional
	public int revokeAllOwnSessions(AuthenticatedUser principal, String ip, String userAgent) {
		UUID userId = principal.userId();
		int count = 0;
		for (AuthSession session : authSessionRepository.findByUserIdAndRevokedAtIsNull(userId)) {
			revokeSession(session, REASON_LOGOUT, ip, userAgent);
			count++;
		}
		return count;
	}

	@Transactional
	public int revokeUserSessions(UUID userId, AuthenticatedUser principal, String ip, String userAgent) {
		int count = 0;
		for (AuthSession session : authSessionRepository.findByUserIdAndRevokedAtIsNull(userId)) {
			revokeSession(session, "ADMIN_REVOKE", ip, userAgent);
			count++;
		}
		auditService.record(AuditService.ACTOR_USER, principal.userId(), "AUTH_SESSIONS_REVOKED_ADMIN", AuditService.OUTCOME_SUCCESS, null, ENTITY_USER, userId.toString(), ip, userAgent);
		return count;
	}

	@Transactional(readOnly = true)
	public List<SessionView> listOwnSessions(AuthenticatedUser principal) {
		Instant now = clock.instant();
		UUID currentSessionId = principal.sessionId();
		return authSessionRepository.findByUserIdAndRevokedAtIsNull(principal.userId()).stream()
				.filter(session -> session.getExpiresAt().isAfter(now))
				.sorted(java.util.Comparator.comparing(AuthSession::getCreatedAt).reversed())
				.map(session -> toSessionView(session, currentSessionId))
				.toList();
	}

	@Transactional
	public boolean revokeOwnSession(AuthenticatedUser principal, UUID sessionId, String ip, String userAgent) {
		AuthSession session = authSessionRepository.findById(sessionId)
				.filter(candidate -> candidate.getUser().getId().equals(principal.userId()))
				.orElseThrow(() -> new NotFoundException("Session introuvable."));
		return revokeSession(session, REASON_USER_REVOKED, ACTION_SESSION_REVOKED, ip, userAgent);
	}

	@Transactional
	public int revokeOtherOwnSessions(AuthenticatedUser principal, String ip, String userAgent) {
		int count = 0;
		for (AuthSession session : authSessionRepository.findByUserIdAndRevokedAtIsNull(principal.userId())) {
			if (!session.getId().equals(principal.sessionId())
					&& revokeSession(session, REASON_USER_REVOKED, ACTION_SESSION_REVOKED, ip, userAgent)) {
				count++;
			}
		}
		return count;
	}

	private void revokeSession(AuthSession session, String reason, String ip, String userAgent) {
		revokeSession(session, reason, ACTION_LOGOUT, ip, userAgent);
	}

	private boolean revokeSession(AuthSession session, String reason, String action, String ip, String userAgent) {
		Instant now = clock.instant();
		if (session.getRevokedAt() != null) {
			auditService.record(AuditService.ACTOR_USER, session.getUser().getId(), action,
					AuditService.OUTCOME_SUCCESS, REASON_ALREADY_REVOKED, ENTITY_SESSION,
					session.getId().toString(), ip, userAgent);
			return false;
		}
		session.setRevokedAt(now);
		session.setRevokedReason(reason);
		authSessionRepository.save(session);
		for (RefreshToken refreshToken : refreshTokenRepository.findBySessionId(session.getId())) {
			if (refreshToken.getRevokedAt() == null) {
				refreshToken.setRevokedAt(now);
				refreshTokenRepository.save(refreshToken);
			}
		}
		auditService.record(AuditService.ACTOR_USER, session.getUser().getId(), action,
				AuditService.OUTCOME_SUCCESS, reason, ENTITY_SESSION, session.getId().toString(), ip, userAgent);
		return true;
	}

	private static SessionView toSessionView(AuthSession session, UUID currentSessionId) {
		return new SessionView(session.getId(), session.getDeviceId(), session.getIp(), session.getUserAgent(),
				session.getCreatedAt(), session.getLastSeenAt(), session.getExpiresAt(),
				session.getId().equals(currentSessionId));
	}
	private AuthResult openSession(User user, LoginRequest request, String identifierHash, String ip, String userAgent,
			Instant now) {		Instant expiry = now.plus(properties.getRefreshTokenTtl());
		String deviceId = request.deviceInfo() != null ? truncate(request.deviceInfo().deviceId(), 100) : null;

		AuthSession session = authSessionRepository.save(new AuthSession(user, deviceId, ip, userAgent, expiry));
		String presentedRefreshToken = tokenHasher.newRefreshToken();

		RefreshToken refreshToken = refreshTokenRepository.save(
				new RefreshToken(session, user, tokenHasher.sha256Hex(presentedRefreshToken), session.getId(), expiry));

		user.setFailedLoginAttempts(0);
		user.setLockedUntil(null);
		user.setLastLoginAt(now);
		userRepository.save(user);

		String accessToken = jwtTokenService.issueAccessToken(user.getId(), session.getId(), user.getAuthzVersion());
		List<String> roles = assignmentRepository.findRoleCodesByUserId(user.getId());

		recordAttempt(user, identifierHash, ip, userAgent, true, null);
		auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_LOGIN_SUCCESS,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_SESSION, session.getId().toString(), ip, userAgent);

		return AuthResult.success(new AuthResult.TokenBundle(accessToken, presentedRefreshToken,
				jwtTokenService.accessTokenExpiresInSeconds(), user.getId(), fullName(user), roles));
	}

	private AuthResult rotate(RefreshToken current, AuthSession session, User user, String ip, String userAgent,
			Instant now) {
		Instant expiry = now.plus(properties.getRefreshTokenTtl());
		String presentedRefreshToken = tokenHasher.newRefreshToken();
		RefreshToken replacement = refreshTokenRepository.save(new RefreshToken(session, user,
				tokenHasher.sha256Hex(presentedRefreshToken), current.getFamilyId(), expiry));

		current.setUsedAt(now);
		current.setReplacedById(replacement.getId());
		refreshTokenRepository.save(current);

		session.setLastSeenAt(now);
		session.setExpiresAt(expiry);
		authSessionRepository.save(session);

		String accessToken = jwtTokenService.issueAccessToken(user.getId(), session.getId(), user.getAuthzVersion());
		List<String> roles = assignmentRepository.findRoleCodesByUserId(user.getId());

		auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_REFRESH_ROTATED,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_SESSION, session.getId().toString(), ip, userAgent);

		return AuthResult.success(new AuthResult.TokenBundle(accessToken, presentedRefreshToken,
				jwtTokenService.accessTokenExpiresInSeconds(), user.getId(), fullName(user), roles));
	}

	private AuthResult detectReuse(RefreshToken current, AuthSession session, String ip, String userAgent,
			Instant now) {
		log.warn("Réutilisation d'un refresh token détectée : révocation de la famille [familyId={}]",
				current.getFamilyId());
		for (RefreshToken sibling : refreshTokenRepository.findByFamilyId(current.getFamilyId())) {
			if (sibling.getRevokedAt() == null) {
				sibling.setRevokedAt(now);
				refreshTokenRepository.save(sibling);
			}
		}
		if (session.getRevokedAt() == null) {
			session.setRevokedAt(now);
			session.setRevokedReason(REASON_REUSE_DETECTED);
			authSessionRepository.save(session);
		}
		auditService.record(AuditService.ACTOR_USER, current.getUser().getId(), ACTION_REFRESH_REUSE_DETECTED,
				AuditService.OUTCOME_FAILURE, REASON_REUSE_DETECTED, ENTITY_SESSION, session.getId().toString(),
				ip, userAgent);
		return AuthResult.rejected();
	}

	private void rejectLogin(User user, String identifierHash, String ip, String userAgent, Instant now,
			String reason) {
		recordAttempt(user, identifierHash, ip, userAgent, false, reason);
		auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_LOGIN_FAILED,
				AuditService.OUTCOME_FAILURE, reason, ENTITY_USER, user.getId().toString(), ip, userAgent);
	}

	private void recordAttempt(User user, String identifierHash, String ip, String userAgent, boolean successful,
			String failureReason) {
		loginAttemptRepository.save(new LoginAttempt(user, identifierHash, truncate(ip, 45),
				truncate(userAgent, 500), successful, failureReason));
	}

	private static String fullName(User user) {
		return (user.getFirstName() + " " + user.getLastName()).trim();
	}

	private static String normalizeEmail(String value) {
		return value == null ? "" : value.trim().toLowerCase(java.util.Locale.ROOT);
	}

	private static String truncate(String value, int max) {
		if (value == null) {
			return null;
		}
		return value.length() <= max ? value : value.substring(0, max);
	}
}
