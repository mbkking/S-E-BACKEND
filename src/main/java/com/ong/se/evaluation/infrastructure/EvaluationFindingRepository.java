// Repository JPA EvaluationFinding du module M7.
package com.ong.se.evaluation.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.evaluation.domain.EvaluationFinding;
public interface EvaluationFindingRepository extends JpaRepository<EvaluationFinding, UUID> { List<EvaluationFinding> findByEvaluationId(UUID evaluationId); }
