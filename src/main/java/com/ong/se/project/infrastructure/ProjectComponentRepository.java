// Repository JPA ProjectComponent du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectComponent;
public interface ProjectComponentRepository extends JpaRepository<ProjectComponent, UUID> {
 List<ProjectComponent> findByProjectIdOrderBySortOrderAscCreatedAtAsc(UUID projectId);
 Optional<ProjectComponent> findByIdAndProjectId(UUID id, UUID projectId);
}
