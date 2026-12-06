// Repository JPA Attachment du module M4.
package com.ong.se.collection.infrastructure;
import java.time.Instant; import java.util.Collection; import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.collection.domain.AttachmentEntity;
public interface AttachmentRepository extends JpaRepository<AttachmentEntity, UUID> {
 List<AttachmentEntity> findBySubmissionId(UUID submissionId);
 List<AttachmentEntity> findBySubmissionIdOrderByCreatedAtAsc(UUID submissionId);
 Optional<AttachmentEntity> findBySubmissionIdAndClientUuid(UUID submissionId, UUID clientUuid);
 List<AttachmentEntity> findByStatusInAndCreatedAtBefore(Collection<String> statuses, Instant cutoff);
}
