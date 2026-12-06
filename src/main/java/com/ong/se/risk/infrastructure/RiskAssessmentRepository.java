// Repository JPA RiskAssessment du module M9.
package com.ong.se.risk.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.risk.domain.RiskAssessment;
import com.ong.se.risk.domain.RiskAssessmentType;
public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, UUID> { List<RiskAssessment> findByRiskIdOrderByAssessedAtDesc(UUID riskId); List<RiskAssessment> findByRiskIdAndTypeOrderByAssessedAtDesc(UUID riskId, RiskAssessmentType type); }
