package com.ong.se.platform.infrastructure;
import java.util.List; import java.util.UUID; import org.springframework.data.jpa.repository.JpaRepository; import com.ong.se.platform.domain.PlatformClientModule;
public interface PlatformClientModuleRepository extends JpaRepository<PlatformClientModule, PlatformClientModule.Pk> {
    List<PlatformClientModule> findByClientId(UUID clientId);
}
