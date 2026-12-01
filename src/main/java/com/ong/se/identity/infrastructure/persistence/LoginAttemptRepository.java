// Classe Java LoginAttemptRepository du backend S&E.
package com.ong.se.identity.infrastructure.persistence;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.identity.domain.LoginAttempt;

public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, UUID> {

	List<LoginAttempt> findByUserId(UUID userId);
}
