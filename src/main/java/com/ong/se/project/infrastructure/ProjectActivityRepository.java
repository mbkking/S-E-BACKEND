// Repository JPA ProjectActivity du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectActivity;
public interface ProjectActivityRepository extends JpaRepository<ProjectActivity, UUID> {
 Page<ProjectActivity> findByProjectId(UUID projectId, Pageable pageable);
 List<ProjectActivity> findByProjectId(UUID projectId);
 Optional<ProjectActivity> findByIdAndProjectId(UUID id, UUID projectId);
 boolean existsBySubcomponentId(UUID subcomponentId);
}
