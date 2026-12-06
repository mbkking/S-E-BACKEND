// Repository JPA EvaluationFindingEvidence du module M7.
package com.ong.se.evaluation.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.evaluation.domain.EvaluationFindingEvidence;

public interface EvaluationFindingEvidenceRepository extends JpaRepository<EvaluationFindingEvidence, UUID> {
    List<EvaluationFindingEvidence> findByFindingId(UUID findingId);
    List<EvaluationFindingEvidence> findByFindingIdIn(Collection<UUID> findingIds);
}
