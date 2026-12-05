// Classe Java PasswordService du backend S&E.
package com.ong.se.identity.application;

import java.time.Clock;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.audit.AuditService;
import com.ong.se.common.security.InMemoryRateLimiter;
import com.ong.se.common.security.PermissionEvaluator;
import com.ong.se.identity.domain.PasswordResetToken;
import com.ong.se.identity.domain.User;
import com.ong.se.identity.infrastructure.mail.PasswordResetMailer;
import com.ong.se.identity.infrastructure.persistence.PasswordResetTokenRepository;
import com.ong.se.identity.infrastructure.persistence.UserRepository;

@Service
public class PasswordService {

	private static final Logger log = LoggerFactory.getLogger(PasswordService.class);

	public static final String ACTION_RESET_REQUESTED = "AUTH_PASSWORD_RESET_REQUESTED";
	public static final String ACTION_RESET_SUCCESS = "AUTH_PASSWORD_RESET_SUCCESS";
	public static final String ACTION_RESET_FAILED = "AUTH_PASSWORD_RESET_FAILED";
	public static final String ACTION_CHANGE_SUCCESS = "AUTH_PASSWORD_CHANGED";
	public static final String ACTION_CHANGE_FAILED = "AUTH_PASSWORD_CHANGE_FAILED";

	private static final String ENTITY_USER = "USER";
	private static final String ENTITY_SESSION = "AUTH_SESSION";

	private static final String REASON_UNKNOWN_USER = "UNKNOWN_USER";
	private static final String REASON_MAIL_SEND_FAILED = "MAIL_SEND_FAILED";
	private static final String REASON_TOKEN_UNKNOWN = "TOKEN_UNKNOWN";
	private static final String REASON_TOKEN_USED = "TOKEN_USED";
	private static final String REASON_TOKEN_EXPIRED = "TOKEN_EXPIRED";
	private static final String REASON_ACCOUNT_DISABLED = "ACCOUNT_DISABLED";
	private static final String REASON_INVALID_PASSWORD = "INVALID_PASSWORD";

	private static final String REVOKE_RESET = "PASSWORD_RESET";
	private static final String REVOKE_CHANGE = "PASSWORD_CHANGED";

	private final UserRepository userRepository;
	private final PasswordResetTokenRepository resetTokenRepository;
	private final SessionRevocationService sessionRevocationService;
	private final PasswordEncoder passwordEncoder;
	private final PasswordPolicy passwordPolicy;
	private final PasswordResetMailer mailer;
	private final TokenHasher tokenHasher;
	private final AuditService auditService;
	private final InMemoryRateLimiter rateLimiter;
	private final AuthProperties properties;
	private final Clock clock;
	private final PermissionEvaluator permissionEvaluator;

	public PasswordService(UserRepository userRepository, PasswordResetTokenRepository resetTokenRepository,
			SessionRevocationService sessionRevocationService,
			PasswordEncoder passwordEncoder, PasswordPolicy passwordPolicy, PasswordResetMailer mailer,
			TokenHasher tokenHasher, AuditService auditService, InMemoryRateLimiter rateLimiter,
			AuthProperties properties, Clock clock, PermissionEvaluator permissionEvaluator) {
		this.userRepository = userRepository;
		this.resetTokenRepository = resetTokenRepository;
		this.sessionRevocationService = sessionRevocationService;
		this.passwordEncoder = passwordEncoder;
		this.passwordPolicy = passwordPolicy;
		this.mailer = mailer;
		this.tokenHasher = tokenHasher;
		this.auditService = auditService;
		this.rateLimiter = rateLimiter;
		this.properties = properties;
		this.clock = clock;
		this.permissionEvaluator = permissionEvaluator;
	}

	@Transactional
	public PasswordResult forgotPassword(String email, String ip, String userAgent) {

		if (!mailer.isSendable()) {
			return PasswordResult.mailUnavailable();
		}

		String normalized = normalizeEmail(email);
		AuthProperties.RateLimit limit = properties.getForgot();
		String rateKey = "forgot:" + tokenHasher.sha256Hex(normalized) + "|" + ip;
		if (!rateLimiter.tryAcquire(rateKey, limit.getMaxAttempts(), limit.getWindow())) {
			log.warn("Rate limiting forgot-password dépassé [requestId={}]",
					com.ong.se.common.web.RequestContext.requestId());
			return PasswordResult.rateLimited();
		}

		Instant now = clock.instant();
		User user = userRepository.findByEmail(normalized).orElse(null);
		if (user == null) {
			auditService.record(AuditService.ACTOR_ANONYMOUS, null, ACTION_RESET_REQUESTED,
					AuditService.OUTCOME_SUCCESS, REASON_UNKNOWN_USER, null, null, ip, userAgent);
			return PasswordResult.success();
		}

		for (PasswordResetToken previous : resetTokenRepository.findByUserId(user.getId())) {
			if (previous.getUsedAt() == null) {
				previous.setUsedAt(now);
				resetTokenRepository.save(previous);
			}
		}

		String rawToken = tokenHasher.newRefreshToken();
		resetTokenRepository.save(new PasswordResetToken(user, tokenHasher.sha256Hex(rawToken),
				now.plus(properties.getResetTokenTtl()), truncate(ip, 45)));

		boolean sent;
		try {
			mailer.sendResetLink(user.getEmail(), rawToken);
			sent = true;
		}
		catch (RuntimeException ex) {
			sent = false;
			log.warn("Échec d'envoi de l'email de réinitialisation (détail non journalisé)");
		}

		auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_RESET_REQUESTED,
				sent ? AuditService.OUTCOME_SUCCESS : AuditService.OUTCOME_FAILURE,
				sent ? null : REASON_MAIL_SEND_FAILED, ENTITY_USER, user.getId().toString(), ip, userAgent);
		return PasswordResult.success();
	}

	@Transactional
	public PasswordResult resetPassword(String presentedToken, String newPassword, String ip, String userAgent) {
		AuthProperties.RateLimit limit = properties.getReset();
		String tokenHash = tokenHasher.sha256Hex(presentedToken == null ? "" : presentedToken);
		String rateKey = "reset:" + tokenHash + "|" + ip;
		if (!rateLimiter.tryAcquire(rateKey, limit.getMaxAttempts(), limit.getWindow())) {
			log.warn("Rate limiting reset-password dépassé [requestId={}]",
					com.ong.se.common.web.RequestContext.requestId());
			return PasswordResult.rateLimited();
		}

		passwordPolicy.validate(newPassword, "newPassword");

		Instant now = clock.instant();
		PasswordResetToken token = resetTokenRepository.findByTokenHash(tokenHash).orElse(null);
		if (token == null) {
			return rejectReset(null, REASON_TOKEN_UNKNOWN, ip, userAgent);
		}
		if (token.getUsedAt() != null) {
			return rejectReset(token.getUser(), REASON_TOKEN_USED, ip, userAgent);
		}
		if (!token.getExpiresAt().isAfter(now)) {
			return rejectReset(token.getUser(), REASON_TOKEN_EXPIRED, ip, userAgent);
		}

		User user = token.getUser();
		if (!user.isActive()) {
			return rejectReset(user, REASON_ACCOUNT_DISABLED, ip, userAgent);
		}

		token.setUsedAt(now);
		resetTokenRepository.save(token);
		invalidateOtherResetTokens(user, now);

		applyNewPassword(user, newPassword, now);

		int revokedSessions = sessionRevocationService.revokeSessions(user.getId(), null, REVOKE_RESET);

		auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_RESET_SUCCESS,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_USER, user.getId().toString(), ip, userAgent);
		log.info("Mot de passe réinitialisé [userId={}, sessionsRévoquées={}]", user.getId(), revokedSessions);
		return PasswordResult.success();
	}

	@Transactional
	public PasswordResult changePassword(UUID userId, UUID currentSessionId, String currentPassword,
			String newPassword, String ip, String userAgent) {
		passwordPolicy.validate(newPassword, "newPassword");

		Instant now = clock.instant();
		User user = userId == null ? null : userRepository.findById(userId).orElse(null);
		if (user == null || !user.isActive() || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
			auditService.record(user == null ? AuditService.ACTOR_ANONYMOUS : AuditService.ACTOR_USER,
					user == null ? null : user.getId(), ACTION_CHANGE_FAILED, AuditService.OUTCOME_FAILURE,
					user != null && !user.isActive() ? REASON_ACCOUNT_DISABLED : REASON_INVALID_PASSWORD,
					ENTITY_USER, user == null ? null : user.getId().toString(), ip, userAgent);
			return PasswordResult.rejected();
		}

		applyNewPassword(user, newPassword, now);
		int revokedSessions = sessionRevocationService.revokeSessions(user.getId(), currentSessionId, REVOKE_CHANGE);

		auditService.record(AuditService.ACTOR_USER, user.getId(), ACTION_CHANGE_SUCCESS,
				AuditService.OUTCOME_SUCCESS, null, ENTITY_SESSION,
				currentSessionId == null ? null : currentSessionId.toString(), ip, userAgent);
		log.info("Mot de passe changé [userId={}, autresSessionsRévoquées={}]", user.getId(), revokedSessions);
		return PasswordResult.success();
	}

	private void applyNewPassword(User user, String newPassword, Instant now) {
		user.setPasswordHash(passwordEncoder.encode(newPassword));
		user.setMustChangePassword(false);
		user.setPasswordChangedAt(now);
		user.setFailedLoginAttempts(0);
		user.setLockedUntil(null);
		userRepository.save(user);
		// Le snapshot d'autorisation met en cache mustChangePassword : il doit
		// etre invalide pour que le blocage B-04 cesse immediatement.
		permissionEvaluator.invalidate(user.getId());
	}

	private PasswordResult rejectReset(User user, String reason, String ip, String userAgent) {
		auditService.record(user == null ? AuditService.ACTOR_ANONYMOUS : AuditService.ACTOR_USER,
				user == null ? null : user.getId(), ACTION_RESET_FAILED, AuditService.OUTCOME_FAILURE, reason,
				ENTITY_USER, user == null ? null : user.getId().toString(), ip, userAgent);
		return PasswordResult.rejected();
	}

	private void invalidateOtherResetTokens(User user, Instant now) {
		for (PasswordResetToken other : resetTokenRepository.findByUserId(user.getId())) {
			if (other.getUsedAt() == null) {
				other.setUsedAt(now);
				resetTokenRepository.save(other);
			}
		}
	}

	private static String normalizeEmail(String value) {
		return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
	}

	private static String truncate(String value, int max) {
		if (value == null) {
			return null;
		}
		return value.length() <= max ? value : value.substring(0, max);
	}
}
