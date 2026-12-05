// Repository JPA Donor du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.project.domain.Donor;

public interface DonorRepository extends JpaRepository<Donor, UUID>, JpaSpecificationExecutor<Donor> {

	List<Donor> findByOrganizationIdOrderByNameAsc(UUID organizationId);

	Optional<Donor> findByIdAndOrganizationId(UUID id, UUID organizationId);

	Optional<Donor> findByOrganizationIdAndCode(UUID organizationId, String code);

	boolean existsByOrganizationIdAndCodeIgnoreCase(UUID organizationId, String code);
}
