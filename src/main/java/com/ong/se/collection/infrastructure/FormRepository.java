// Repository JPA Form du module M4.
package com.ong.se.collection.infrastructure;
import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.ong.se.collection.domain.FormEntity;
public interface FormRepository extends JpaRepository<FormEntity, UUID>, JpaSpecificationExecutor<FormEntity> {
 Optional<FormEntity> findByProjectIdAndCode(UUID projectId, String code);
}
