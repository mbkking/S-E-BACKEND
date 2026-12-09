// Repository JPA ActivityProgress du module M5.
package com.ong.se.execution.infrastructure;
import java.util.Collection; import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.execution.domain.ActivityProgress;
public interface ActivityProgressRepository extends JpaRepository<ActivityProgress, UUID> {
    List<ActivityProgress> findByActivityIdOrderByReportedAtDescCreatedAtDesc(UUID activityId);
    List<ActivityProgress> findByActivityIdInOrderByReportedAtDescCreatedAtDesc(Collection<UUID> activityIds);
    List<ActivityProgress> findByProjectIdOrderByReportedAtDesc(UUID projectId);
}
