// Repository JPA FormVersion du module M4.
package com.ong.se.collection.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.collection.domain.FormVersionEntity;
public interface FormVersionRepository extends JpaRepository<FormVersionEntity, UUID> {
 List<FormVersionEntity> findByFormIdOrderByVersionNumberDesc(UUID formId);
 Optional<FormVersionEntity> findTopByFormIdOrderByVersionNumberDesc(UUID formId);
}
