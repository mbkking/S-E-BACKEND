// Repository JPA RiskMitigationUpdate du module M9.
package com.ong.se.risk.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.risk.domain.RiskMitigationUpdate;
public interface RiskMitigationUpdateRepository extends JpaRepository<RiskMitigationUpdate, UUID> { List<RiskMitigationUpdate> findByMitigationIdOrderByCreatedAtAsc(UUID mitigationId); }
