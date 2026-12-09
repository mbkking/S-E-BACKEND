// Repository JPA ProjectFunding du module M1 Projets et programmes (B25).
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.project.domain.ProjectFunding;

public interface ProjectFundingRepository extends JpaRepository<ProjectFunding, UUID> {

	List<ProjectFunding> findByProject_IdOrderByCreatedAtAscIdAsc(UUID projectId);

	void deleteByProject_Id(UUID projectId);
}
