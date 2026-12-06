// Repository JPA CollectionImportJob du module M4.
package com.ong.se.collection.infrastructure;
import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.collection.domain.ImportJobEntity;
public interface CollectionImportJobRepository extends JpaRepository<ImportJobEntity, UUID> {
 Optional<ImportJobEntity> findByFileSha256AndFormIdAndCreatedById(String fileSha256, UUID formId, UUID createdById);
}
