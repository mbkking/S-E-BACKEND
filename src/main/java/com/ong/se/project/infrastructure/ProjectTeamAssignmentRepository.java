// Repository JPA ProjectTeamAssignment du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectTeamAssignment;
public interface ProjectTeamAssignmentRepository extends JpaRepository<ProjectTeamAssignment, UUID> {
 List<ProjectTeamAssignment> findByProjectId(UUID projectId);
 Optional<ProjectTeamAssignment> findByIdAndProjectId(UUID id, UUID projectId);
}
