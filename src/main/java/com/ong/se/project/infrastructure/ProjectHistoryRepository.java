// Repository JPA ProjectHistory du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.UUID;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectHistory;
public interface ProjectHistoryRepository extends JpaRepository<ProjectHistory, UUID> {
 Page<ProjectHistory> findByProjectId(UUID projectId, Pageable pageable);
}
