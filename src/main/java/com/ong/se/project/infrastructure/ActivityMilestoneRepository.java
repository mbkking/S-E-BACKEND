// Repository JPA ActivityMilestone (A2.3).
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ActivityMilestone;
public interface ActivityMilestoneRepository extends JpaRepository<ActivityMilestone, UUID> {
 List<ActivityMilestone> findByActivityIdAndActiveTrueOrderByPlannedDateAscCreatedAtAsc(UUID activityId);
 Optional<ActivityMilestone> findByIdAndActivityId(UUID id, UUID activityId);
}
