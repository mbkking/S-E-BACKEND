// Repository JPA ProjectCalendarItem du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectCalendarItem;
public interface ProjectCalendarItemRepository extends JpaRepository<ProjectCalendarItem, UUID> {
 List<ProjectCalendarItem> findByProjectIdOrderBySortOrderAscStartDateAsc(UUID projectId);
 void deleteByProjectId(UUID projectId);
}
