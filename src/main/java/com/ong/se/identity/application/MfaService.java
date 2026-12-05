// Service applicatif MFA TOTP (A2.7 MVP).
package com.ong.se.identity.application;
import java.security.SecureRandom;
import java.time.Instant; import java.util.ArrayList; import java.util.List; import java.util.Locale; import java.util.UUID;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.audit.AuditService; import com.ong.se.common.error.ApiException; import com.ong.se.common.error.ErrorCode; import com.ong.se.common.error.NotFoundException; import com.ong.se.common.error.TooManyRequestsException;
import com.ong.se.common.security.AuthenticatedUser; import com.ong.se.common.security.InMemoryRateLimiter; import com.ong.se.common.security.SecretCipher;
import com.ong.se.identity.domain.UserMfa; import com.ong.se.identity.infrastructure.persistence.UserMfaRepository; import com.ong.se.identity.infrastructure.persistence.UserRepository;
@Service
public class MfaService {
    private static final int RECOVERY_CODE_COUNT = 8;
    private static final int RECOVERY_CODE_BYTES = 5;

    private final UserMfaRepository repository; private final UserRepository userRepository; private final TotpService totpService; private final TokenHasher tokenHasher; private final SecretCipher secretCipher; private final AuditService auditService; private final InMemoryRateLimiter rateLimiter; private final AuthProperties properties;
    private final SecureRandom random = new SecureRandom();
    public MfaService(UserMfaRepository repository, UserRepository userRepository, TotpService totpService, TokenHasher tokenHasher, SecretCipher secretCipher, AuditService auditService, InMemoryRateLimiter rateLimiter, AuthProperties properties) { this.repository = repository; this.userRepository = userRepository; this.totpService = totpService; this.tokenHasher = tokenHasher; this.secretCipher = secretCipher; this.auditService = auditService; this.rateLimiter = rateLimiter; this.properties = properties; }

    /** La graine TOTP n'est renvoyee qu'une fois, en clair, lors de l'enrôlement. */
    public record MfaEnrollView(String secret, String otpauthUri, List<String> recoveryCodes) {}
    public record MfaStatusView(boolean enabled, Instant verifiedAt) {}

    @Transactional
    public MfaEnrollView enroll(AuthenticatedUser actor, String ip, String ua) {
        var user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        UserMfa mfa = repository.findByUserId(user.getId()).orElse(null);
        String secret = totpService.generateSecret();
        List<String> recoveryCodes = generateRecoveryCodes();
        if (mfa == null) { mfa = new UserMfa(user.getId(), secretCipher.encrypt(secret)); }
        else { if (mfa.isEnabled()) throw new ApiException(ErrorCode.CONFLICT, "MFA deja active"); mfa.setSecret(secretCipher.encrypt(secret)); }
        mfa.setRecoveryCodeHashes(hashRecoveryCodes(recoveryCodes));
        repository.save(mfa);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "MFA_ENROLL_STARTED", AuditService.OUTCOME_SUCCESS, null, "UserMfa", actor.userId().toString(), ip, ua);
        return new MfaEnrollView(secret, totpService.otpauthUri(secret, "S&E", user.getEmail()), recoveryCodes);
    }

    @Transactional
    public MfaStatusView verifyEnroll(AuthenticatedUser actor, String code, String ip, String ua) {
        enforceRateLimit("verify", actor, ip);
        UserMfa mfa = repository.findByUserId(actor.userId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (!totpService.verify(secretCipher.decrypt(mfa.getSecret()), code)) {
            auditService.record(AuditService.ACTOR_USER, actor.userId(), "MFA_VERIFY_FAILED", AuditService.OUTCOME_FAILURE, "INVALID_CODE", "UserMfa", actor.userId().toString(), ip, ua);
            throw new ApiException(ErrorCode.BAD_REQUEST, "Code MFA invalide");
        }
        mfa.setEnabled(true); mfa.setVerifiedAt(Instant.now()); repository.save(mfa);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "MFA_ENABLED", AuditService.OUTCOME_SUCCESS, null, "UserMfa", actor.userId().toString(), ip, ua);
        return new MfaStatusView(true, mfa.getVerifiedAt());
    }

    @Transactional
    public void disable(AuthenticatedUser actor, String code, String ip, String ua) {
        enforceRateLimit("disable", actor, ip);
        UserMfa mfa = repository.findByUserId(actor.userId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (!totpService.verify(secretCipher.decrypt(mfa.getSecret()), code)) {
            auditService.record(AuditService.ACTOR_USER, actor.userId(), "MFA_DISABLE_FAILED", AuditService.OUTCOME_FAILURE, "INVALID_CODE", "UserMfa", actor.userId().toString(), ip, ua);
            throw new ApiException(ErrorCode.BAD_REQUEST, "Code MFA invalide");
        }
        repository.delete(mfa);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "MFA_DISABLED", AuditService.OUTCOME_SUCCESS, null, "UserMfa", actor.userId().toString(), ip, ua);
    }

    private void enforceRateLimit(String action, AuthenticatedUser actor, String ip) {
        AuthProperties.RateLimit limit = properties.getMfa();
        String key = "mfa:" + action + ":" + actor.userId() + "|" + ip;
        if (!rateLimiter.tryAcquire(key, limit.getMaxAttempts(), limit.getWindow())) {
            throw new TooManyRequestsException("Trop de tentatives MFA. Réessayez plus tard.");
        }
    }

    @Transactional(readOnly = true)
    public MfaStatusView status(AuthenticatedUser actor) {
        return repository.findByUserId(actor.userId()).map(m -> new MfaStatusView(m.isEnabled(), m.getVerifiedAt())).orElse(new MfaStatusView(false, null));
    }

    @Transactional(readOnly = true)
    public boolean isEnabled(UUID userId) { return repository.findByUserId(userId).map(UserMfa::isEnabled).orElse(false); }

    @Transactional(readOnly = true)
    public boolean verifyCode(UUID userId, String code) {
        UserMfa mfa = repository.findByUserId(userId).orElse(null);
        if (mfa == null || !mfa.isEnabled()) return false;
        return totpService.verify(secretCipher.decrypt(mfa.getSecret()), code);
    }

    /**
     * Verifie un code de connexion : code TOTP d'abord, puis code de secours.
     * Un code de secours n'est valable qu'une seule fois : il est retire des
     * hashes stockes des qu'il est consomme.
     */
    @Transactional
    public boolean verifyCodeOrRecovery(UUID userId, String code) {
        if (code == null || code.isBlank()) {
            return false;
        }
        UserMfa mfa = repository.findByUserId(userId).orElse(null);
        if (mfa == null || !mfa.isEnabled()) {
            return false;
        }
        if (totpService.verify(secretCipher.decrypt(mfa.getSecret()), code)) {
            return true;
        }
        return consumeRecoveryCode(mfa, code);
    }

    private boolean consumeRecoveryCode(UserMfa mfa, String code) {
        String stored = mfa.getRecoveryCodeHashes();
        if (stored == null || stored.isBlank()) {
            return false;
        }
        String candidate = tokenHasher.sha256Hex(code.trim().toUpperCase(Locale.ROOT));
        List<String> hashes = new ArrayList<>(List.of(stored.split(",")));
        if (!hashes.remove(candidate)) {
            return false;
        }
        mfa.setRecoveryCodeHashes(String.join(",", hashes));
        repository.save(mfa);
        return true;
    }

    private List<String> generateRecoveryCodes() {
        List<String> codes = new ArrayList<>(RECOVERY_CODE_COUNT);
        for (int i = 0; i < RECOVERY_CODE_COUNT; i++) {
            byte[] bytes = new byte[RECOVERY_CODE_BYTES];
            random.nextBytes(bytes);
            StringBuilder code = new StringBuilder(RECOVERY_CODE_BYTES * 2);
            for (byte b : bytes) {
                code.append(String.format("%02X", b));
            }
            codes.add(code.toString());
        }
        return codes;
    }

    private String hashRecoveryCodes(List<String> codes) {
        List<String> hashes = new ArrayList<>(codes.size());
        for (String code : codes) {
            hashes.add(tokenHasher.sha256Hex(code));
        }
        return String.join(",", hashes);
    }
}
