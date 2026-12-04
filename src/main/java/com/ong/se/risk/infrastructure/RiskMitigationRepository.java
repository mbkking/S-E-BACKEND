// Repository JPA RiskMitigation du module M9.
package com.ong.se.risk.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.risk.domain.RiskMitigation;
public interface RiskMitigationRepository extends JpaRepository<RiskMitigation, UUID> { List<RiskMitigation> findByRiskId(UUID riskId); }
