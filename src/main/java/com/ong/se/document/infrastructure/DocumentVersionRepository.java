// Repository JPA DocumentVersion du module M10.
package com.ong.se.document.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.document.domain.DocumentVersion;
public interface DocumentVersionRepository extends JpaRepository<DocumentVersion, UUID> { List<DocumentVersion> findByDocumentIdOrderByVersionNumberDesc(UUID documentId); Optional<DocumentVersion> findTopByDocumentIdOrderByVersionNumberDesc(UUID documentId); Optional<DocumentVersion> findByUploadSessionId(String uploadSessionId); }
