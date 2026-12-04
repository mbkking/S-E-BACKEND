// Repository JPA Recommendation du module M7.
package com.ong.se.evaluation.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.evaluation.domain.Recommendation;
public interface RecommendationRepository extends JpaRepository<Recommendation, UUID> {
 List<Recommendation> findByEvaluationId(UUID evaluationId);
 List<Recommendation> findByEvaluation_Project_Id(UUID projectId);
}
