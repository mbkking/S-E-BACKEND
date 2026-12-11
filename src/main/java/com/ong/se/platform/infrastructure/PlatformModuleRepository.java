package com.ong.se.platform.infrastructure;
import java.util.Optional; import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository; import com.ong.se.platform.domain.PlatformModule;
public interface PlatformModuleRepository extends JpaRepository<PlatformModule, UUID> {
    Optional<PlatformModule> findByCodeIgnoreCase(String code);
}
