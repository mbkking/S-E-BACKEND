// Repository JPA EvaluationHistory du module M7.
package com.ong.se.evaluation.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.evaluation.domain.EvaluationHistory;

public interface EvaluationHistoryRepository extends JpaRepository<EvaluationHistory, UUID> {
    List<EvaluationHistory> findByEvaluationIdOrderByOccurredAtAsc(UUID evaluationId);
}
