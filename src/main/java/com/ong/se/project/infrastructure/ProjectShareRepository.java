// Repository JPA des partages projet (A1.2 MVP).
package com.ong.se.project.infrastructure;
import java.time.Instant; import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.ong.se.project.domain.ProjectShare;
public interface ProjectShareRepository extends JpaRepository<ProjectShare, UUID> {
    List<ProjectShare> findByProjectIdAndRevokedAtIsNullOrderByCreatedAtDesc(UUID projectId);
    Optional<ProjectShare> findByProjectIdAndUserIdAndRevokedAtIsNull(UUID projectId, UUID userId);
    boolean existsByProjectIdAndUserIdAndRevokedAtIsNull(UUID projectId, UUID userId);

    @Query("""
            select distinct s.project.id from ProjectShare s
            where s.user.id = :userId and s.revokedAt is null
              and (s.expiresAt is null or s.expiresAt > :now)""")
    List<UUID> findActiveProjectIdsByUserId(@Param("userId") UUID userId, @Param("now") Instant now);
}
