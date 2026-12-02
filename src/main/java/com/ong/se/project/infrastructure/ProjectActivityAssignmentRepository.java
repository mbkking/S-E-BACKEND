// Repository JPA ProjectActivityAssignment du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectActivityAssignment;
public interface ProjectActivityAssignmentRepository extends JpaRepository<ProjectActivityAssignment, UUID> {
 List<ProjectActivityAssignment> findByActivityId(UUID activityId);
 Optional<ProjectActivityAssignment> findByIdAndActivityId(UUID id, UUID activityId);
}
