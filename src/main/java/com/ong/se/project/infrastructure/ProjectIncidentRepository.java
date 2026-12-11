package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.project.domain.ProjectIncident;

public interface ProjectIncidentRepository extends JpaRepository<ProjectIncident, UUID> {

	List<ProjectIncident> findByProjectIdOrderByCreatedAtDesc(UUID projectId);

	Optional<ProjectIncident> findByIdAndProjectId(UUID id, UUID projectId);
}
