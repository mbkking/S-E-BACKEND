// Repository JPA Risk du module M9.
package com.ong.se.risk.infrastructure;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.ong.se.risk.domain.Risk;
public interface RiskRepository extends JpaRepository<Risk, UUID>, JpaSpecificationExecutor<Risk> {
    java.util.List<Risk> findByProjectId(UUID projectId);
}
