// Repository JPA DashboardExportJob du module M6.
package com.ong.se.dashboard.infrastructure;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.dashboard.domain.DashboardExportJob;
public interface DashboardExportJobRepository extends JpaRepository<DashboardExportJob, UUID> {
    Optional<DashboardExportJob> findByIdAndRequestedById(UUID id, UUID requestedById);
}
