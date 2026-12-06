// Repository JPA EvaluationEvaluator du module M7.
package com.ong.se.evaluation.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.evaluation.domain.EvaluationEvaluator;

public interface EvaluationEvaluatorRepository extends JpaRepository<EvaluationEvaluator, UUID> {
    List<EvaluationEvaluator> findByEvaluationIdOrderByRoleAscAddedAtAsc(UUID evaluationId);
    Optional<EvaluationEvaluator> findByEvaluationIdAndUserId(UUID evaluationId, UUID userId);
    long countByEvaluationIdAndRole(UUID evaluationId, com.ong.se.evaluation.domain.EvaluationEvaluatorRole role);
}
