// Classe Java AuthSessionRepository du backend S&E.
package com.ong.se.identity.infrastructure.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.identity.domain.AuthSession;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

	List<AuthSession> findByUserIdAndRevokedAtIsNull(UUID userId);
}
