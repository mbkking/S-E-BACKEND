// Repository JPA ProjectSubcomponent du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectSubcomponent;
public interface ProjectSubcomponentRepository extends JpaRepository<ProjectSubcomponent, UUID> {
 List<ProjectSubcomponent> findByComponentIdOrderBySortOrderAscCreatedAtAsc(UUID componentId);
 List<ProjectSubcomponent> findByComponentProjectIdOrderBySortOrderAscCreatedAtAsc(UUID projectId);
 Optional<ProjectSubcomponent> findByIdAndComponentId(UUID id, UUID componentId);
 boolean existsByComponentId(UUID componentId);
}
