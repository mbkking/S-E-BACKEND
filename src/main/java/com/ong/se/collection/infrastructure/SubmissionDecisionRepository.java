// Repository JPA SubmissionDecision du module M4.
package com.ong.se.collection.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.collection.domain.SubmissionDecisionEntity;
public interface SubmissionDecisionRepository extends JpaRepository<SubmissionDecisionEntity, UUID> {
 List<SubmissionDecisionEntity> findBySubmissionIdOrderByCreatedAtAsc(UUID submissionId);
}
