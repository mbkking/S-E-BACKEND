// Classe Java ProjectRefRepository du backend S&E.
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.project.domain.ProjectRef;
import com.ong.se.project.domain.ProjectStatus;

public interface ProjectRefRepository extends JpaRepository<ProjectRef, UUID>, JpaSpecificationExecutor<ProjectRef> {

	List<ProjectRef> findByOrganizationId(UUID organizationId);

	List<ProjectRef> findByOrganizationIdAndDeletedAtIsNull(UUID organizationId);

	Optional<ProjectRef> findByIdAndDeletedAtIsNull(UUID id);

	Optional<ProjectRef> findByOrganizationIdAndCode(UUID organizationId, String code);

	boolean existsByProgram_IdAndDeletedAtIsNull(UUID programId);

	long countByDonor_Id(UUID donorId);

	long countByDonor_IdAndStatusNot(UUID donorId, ProjectStatus status);
}
