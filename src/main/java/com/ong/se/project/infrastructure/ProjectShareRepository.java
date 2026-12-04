// Repository JPA des partages projet (A1.2 MVP).
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectShare;
public interface ProjectShareRepository extends JpaRepository<ProjectShare, UUID> {
    List<ProjectShare> findByProjectIdAndRevokedAtIsNullOrderByCreatedAtDesc(UUID projectId);
    Optional<ProjectShare> findByProjectIdAndUserIdAndRevokedAtIsNull(UUID projectId, UUID userId);
    boolean existsByProjectIdAndUserIdAndRevokedAtIsNull(UUID projectId, UUID userId);
}
