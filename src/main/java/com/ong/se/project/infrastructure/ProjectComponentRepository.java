// Repository JPA ProjectComponent du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.Collection; import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.ong.se.project.domain.ProjectComponent;
public interface ProjectComponentRepository extends JpaRepository<ProjectComponent, UUID> {
 List<ProjectComponent> findByProjectIdOrderBySortOrderAscCreatedAtAsc(UUID projectId);
 List<ProjectComponent> findByProjectIdInOrderBySortOrderAscCreatedAtAsc(Collection<UUID> projectIds);
 Optional<ProjectComponent> findByIdAndProjectId(UUID id, UUID projectId);
 boolean existsByAxisId(UUID axisId);

 @Query("select distinct c.project.id from ProjectComponent c where c.id in :componentIds")
 List<UUID> findProjectIdsByComponentIdIn(@Param("componentIds") Collection<UUID> componentIds);
}
