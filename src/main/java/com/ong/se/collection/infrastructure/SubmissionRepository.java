// Repository JPA Submission du module M4.
package com.ong.se.collection.infrastructure;
import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.ong.se.collection.domain.SubmissionEntity;
public interface SubmissionRepository extends JpaRepository<SubmissionEntity, UUID>, JpaSpecificationExecutor<SubmissionEntity> {
 Optional<SubmissionEntity> findByClientUuid(UUID clientUuid);
}
