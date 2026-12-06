// Repository JPA Recommendation du module M7.
package com.ong.se.evaluation.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.evaluation.domain.Recommendation;

public interface RecommendationRepository extends JpaRepository<Recommendation, UUID>,
        JpaSpecificationExecutor<Recommendation> {
    List<Recommendation> findByEvaluationIdOrderByCreatedAtAsc(UUID evaluationId);
    List<Recommendation> findByEvaluation_Project_Id(UUID projectId);
    List<Recommendation> findByFindingId(UUID findingId);
    long countByEvaluationId(UUID evaluationId);
}
