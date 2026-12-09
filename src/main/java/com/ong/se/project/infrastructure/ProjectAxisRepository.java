// Repository JPA ProjectAxis du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.project.domain.ProjectAxis;

public interface ProjectAxisRepository extends JpaRepository<ProjectAxis, UUID> {
	List<ProjectAxis> findByProjectIdOrderBySortOrderAscCreatedAtAsc(UUID projectId);
	Optional<ProjectAxis> findByIdAndProjectId(UUID id, UUID projectId);
}
