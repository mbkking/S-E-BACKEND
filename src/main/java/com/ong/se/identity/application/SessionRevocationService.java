// Classe Java SessionRevocationService du backend S&E.
package com.ong.se.identity.application;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.ong.se.identity.domain.AuthSession;
import com.ong.se.identity.domain.RefreshToken;
import com.ong.se.identity.infrastructure.persistence.AuthSessionRepository;
import com.ong.se.identity.infrastructure.persistence.RefreshTokenRepository;

@Service
public class SessionRevocationService {

	private final AuthSessionRepository authSessionRepository;

	private final RefreshTokenRepository refreshTokenRepository;

	private final Clock clock;

	public SessionRevocationService(AuthSessionRepository authSessionRepository,
			RefreshTokenRepository refreshTokenRepository, Clock clock) {
		this.authSessionRepository = authSessionRepository;
		this.refreshTokenRepository = refreshTokenRepository;
		this.clock = clock;
	}

	@Transactional
	public int revokeSessions(UUID userId, UUID keepSessionId, String reason) {
		Instant now = clock.instant();
		int revoked = 0;
		for (AuthSession session : authSessionRepository.findByUserIdAndRevokedAtIsNull(userId)) {
			if (keepSessionId != null && session.getId().equals(keepSessionId)) {
				continue;
			}
			session.setRevokedAt(now);
			session.setRevokedReason(reason);
			authSessionRepository.save(session);
			revoked++;

			for (RefreshToken refreshToken : refreshTokenRepository.findBySessionId(session.getId())) {
				if (refreshToken.getRevokedAt() == null) {
					refreshToken.setRevokedAt(now);
					refreshTokenRepository.save(refreshToken);
				}
			}
		}
		return revoked;
	}
}
