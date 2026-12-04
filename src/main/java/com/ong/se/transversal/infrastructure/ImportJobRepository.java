// Repository JPA ImportJob du module M11.
package com.ong.se.transversal.infrastructure;
import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.transversal.domain.ImportJob;
public interface ImportJobRepository extends JpaRepository<ImportJob, UUID> {
    Optional<ImportJob> findByIdAndRequestedById(UUID id, UUID requestedById);
}
