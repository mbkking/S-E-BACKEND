package com.ong.se.platform.infrastructure;
import java.util.Optional; import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository; import com.ong.se.platform.domain.PlatformClient;
public interface PlatformClientRepository extends JpaRepository<PlatformClient, UUID> {
    Optional<PlatformClient> findByOrganizationId(UUID organizationId);
}
