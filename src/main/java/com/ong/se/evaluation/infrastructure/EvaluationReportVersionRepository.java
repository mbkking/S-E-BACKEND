// Repository JPA EvaluationReportVersion du module M7.
package com.ong.se.evaluation.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.evaluation.domain.EvaluationReportVersion;

public interface EvaluationReportVersionRepository extends JpaRepository<EvaluationReportVersion, UUID> {
    List<EvaluationReportVersion> findByEvaluationIdOrderByVersionNumberDesc(UUID evaluationId);
    Optional<EvaluationReportVersion> findByEvaluationIdAndVersionNumber(UUID evaluationId, int versionNumber);
    Optional<EvaluationReportVersion> findTopByEvaluationIdOrderByVersionNumberDesc(UUID evaluationId);
}
