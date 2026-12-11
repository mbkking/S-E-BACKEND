package com.ong.se.platform.infrastructure;
import java.util.List; import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository; import com.ong.se.platform.domain.PlatformLicense;
public interface PlatformLicenseRepository extends JpaRepository<PlatformLicense, UUID> {
    List<PlatformLicense> findByClientIdOrderByCreatedAtDesc(UUID clientId);
}
