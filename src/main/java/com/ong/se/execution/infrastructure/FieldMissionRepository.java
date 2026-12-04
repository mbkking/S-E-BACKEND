// Repository JPA FieldMission (A1.5).
package com.ong.se.execution.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.execution.domain.FieldMission;
public interface FieldMissionRepository extends JpaRepository<FieldMission, UUID> {
 List<FieldMission> findByProjectIdOrderByPlannedStartDesc(UUID projectId);
}
