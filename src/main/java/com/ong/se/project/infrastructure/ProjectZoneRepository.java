// Repository JPA ProjectZone du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.ProjectZone;
public interface ProjectZoneRepository extends JpaRepository<ProjectZone, UUID> {
 List<ProjectZone> findByProjectId(UUID projectId);
 void deleteByProjectId(UUID projectId);
}
