// Service applicatif MFA TOTP (A2.7 MVP).
package com.ong.se.identity.application;
import java.time.Instant; import java.util.ArrayList; import java.util.List; import java.util.UUID;
import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional;
import com.ong.se.audit.AuditService; import com.ong.se.common.error.ApiException; import com.ong.se.common.error.ErrorCode; import com.ong.se.common.error.NotFoundException;
import com.ong.se.common.security.AuthenticatedUser;
import com.ong.se.identity.domain.UserMfa; import com.ong.se.identity.infrastructure.persistence.UserMfaRepository; import com.ong.se.identity.infrastructure.persistence.UserRepository;
@Service
public class MfaService {
    private final UserMfaRepository repository; private final UserRepository userRepository; private final TotpService totpService; private final TokenHasher tokenHasher; private final AuditService auditService;
    public MfaService(UserMfaRepository repository, UserRepository userRepository, TotpService totpService, TokenHasher tokenHasher, AuditService auditService) { this.repository = repository; this.userRepository = userRepository; this.totpService = totpService; this.tokenHasher = tokenHasher; this.auditService = auditService; }
    public record MfaEnrollView(String secret, String otpauthUri) {}
    public record MfaStatusView(boolean enabled, Instant verifiedAt) {}
    @Transactional
    public MfaEnrollView enroll(AuthenticatedUser actor, String ip, String ua) {
        var user = userRepository.findById(actor.userId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        UserMfa mfa = repository.findByUserId(user.getId()).orElse(null);
        String secret = totpService.generateSecret();
        if (mfa == null) { mfa = new UserMfa(user.getId(), secret); }
        else { if (mfa.isEnabled()) throw new ApiException(ErrorCode.CONFLICT, "MFA deja active"); mfa.setSecret(secret); }
        repository.save(mfa);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "MFA_ENROLL_STARTED", AuditService.OUTCOME_SUCCESS, null, "UserMfa", actor.userId().toString(), ip, ua);
        return new MfaEnrollView(secret, totpService.otpauthUri(secret, "S&E", user.getEmail()));
    }
    @Transactional
    public MfaStatusView verifyEnroll(AuthenticatedUser actor, String code, String ip, String ua) {
        UserMfa mfa = repository.findByUserId(actor.userId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (!totpService.verify(mfa.getSecret(), code)) throw new ApiException(ErrorCode.BAD_REQUEST, "Code MFA invalide");
        mfa.setEnabled(true); mfa.setVerifiedAt(Instant.now()); repository.save(mfa);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "MFA_ENABLED", AuditService.OUTCOME_SUCCESS, null, "UserMfa", actor.userId().toString(), ip, ua);
        return new MfaStatusView(true, mfa.getVerifiedAt());
    }
    @Transactional
    public void disable(AuthenticatedUser actor, String code, String ip, String ua) {
        UserMfa mfa = repository.findByUserId(actor.userId()).orElseThrow(() -> new NotFoundException("Ressource introuvable."));
        if (!totpService.verify(mfa.getSecret(), code)) throw new ApiException(ErrorCode.BAD_REQUEST, "Code MFA invalide");
        repository.delete(mfa);
        auditService.record(AuditService.ACTOR_USER, actor.userId(), "MFA_DISABLED", AuditService.OUTCOME_SUCCESS, null, "UserMfa", actor.userId().toString(), ip, ua);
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
        return totpService.verify(mfa.getSecret(), code);
    }
}
