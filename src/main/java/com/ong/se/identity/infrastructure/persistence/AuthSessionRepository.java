// Classe Java AuthSessionRepository du backend S&E.
package com.ong.se.identity.infrastructure.persistence;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.identity.domain.AuthSession;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

	List<AuthSession> findByUserIdAndRevokedAtIsNull(UUID userId);

	@Query("""
			select count(a)
			from AuthSession a
			where a.id = :sessionId
			  and a.user.id = :userId
			  and a.revokedAt is null
			  and a.expiresAt > :now
			""")
	long countActiveSession(@Param("sessionId") UUID sessionId, @Param("userId") UUID userId,
			@Param("now") Instant now);
}
