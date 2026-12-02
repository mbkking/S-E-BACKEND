// Repository JPA SubmissionVersion du module M4.
package com.ong.se.collection.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.collection.domain.SubmissionVersionEntity;
public interface SubmissionVersionRepository extends JpaRepository<SubmissionVersionEntity, UUID> {
 List<SubmissionVersionEntity> findBySubmissionIdOrderByVersionNumberDesc(UUID submissionId);
 Optional<SubmissionVersionEntity> findTopBySubmissionIdOrderByVersionNumberDesc(UUID submissionId);
}
