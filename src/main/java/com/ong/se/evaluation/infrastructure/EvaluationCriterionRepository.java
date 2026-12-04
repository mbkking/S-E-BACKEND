// Repository JPA EvaluationCriterion du module M7.
package com.ong.se.evaluation.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.evaluation.domain.EvaluationCriterion;
public interface EvaluationCriterionRepository extends JpaRepository<EvaluationCriterion, UUID> { List<EvaluationCriterion> findByEvaluationId(UUID evaluationId); }
