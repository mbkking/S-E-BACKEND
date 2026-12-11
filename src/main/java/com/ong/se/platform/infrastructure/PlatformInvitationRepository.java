package com.ong.se.platform.infrastructure;
import java.util.Optional; import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository; import com.ong.se.platform.domain.PlatformInvitation;
public interface PlatformInvitationRepository extends JpaRepository<PlatformInvitation, UUID> {
    Optional<PlatformInvitation> findByTokenHash(String tokenHash);
}
