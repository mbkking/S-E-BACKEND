// Repository JPA ProjectSector du module M1 Projets et programmes (B26).
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.project.domain.ProjectSector;

public interface ProjectSectorRepository extends JpaRepository<ProjectSector, UUID> {

	List<ProjectSector> findByProject_IdOrderByCreatedAtAsc(UUID projectId);

	List<ProjectSector> findByProject_IdInOrderByCreatedAtAsc(java.util.Collection<UUID> projectIds);

	void deleteByProject_Id(UUID projectId);
}
