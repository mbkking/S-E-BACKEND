// Repository JPA MFA (A2.7 MVP).
package com.ong.se.identity.infrastructure.persistence;
import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.identity.domain.UserMfa;
public interface UserMfaRepository extends JpaRepository<UserMfa, UUID> { Optional<UserMfa> findByUserId(UUID userId); }
