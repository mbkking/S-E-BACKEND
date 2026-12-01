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

/**
 * Révocation des sessions et des refresh tokens (N-03), partagée par le cycle
 * de vie du mot de passe (E4) et l'administration des comptes (E6 :
 * désactivation). La session révoquée rend ses jetons de rafraîchissement
 * inutilisables ; l'access token court reste soumis au contrôle d'autorisation
 * du filtre JWT (compte actif + {@code authz_version}).
 */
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

	/**
	 * Révoque toutes les sessions de l'utilisateur (ou toutes sauf
	 * {@code keepSessionId} s'il est renseigné).
	 *
	 * @return le nombre de sessions révoquées
	 */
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
			// Les jetons de rafraîchissement de la session deviennent inutilisables.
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
