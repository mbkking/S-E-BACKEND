// Classe Java ProjectRefRepository du backend S&E.
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.project.domain.ProjectRef;

public interface ProjectRefRepository extends JpaRepository<ProjectRef, UUID>, JpaSpecificationExecutor<ProjectRef> {

	List<ProjectRef> findByOrganizationId(UUID organizationId);

	Optional<ProjectRef> findByOrganizationIdAndCode(UUID organizationId, String code);
}
