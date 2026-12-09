// Repository JPA ProjectObjective du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectObjective;
import com.ong.se.project.domain.ProjectObjectiveType;
public interface ProjectObjectiveRepository extends JpaRepository<ProjectObjective, UUID> {
  List<ProjectObjective> findByProjectIdOrderBySortOrderAscCreatedAtAsc(UUID projectId);
  List<ProjectObjective> findByProjectIdAndTypeOrderBySortOrderAsc(UUID projectId, ProjectObjectiveType type);
}
