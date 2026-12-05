// Repository JPA Partner du module M1 Projets et programmes.
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.project.domain.Partner;

public interface PartnerRepository extends JpaRepository<Partner, UUID>, JpaSpecificationExecutor<Partner> {

	List<Partner> findByOrganizationIdOrderByNameAsc(UUID organizationId);

	Optional<Partner> findByIdAndOrganizationId(UUID id, UUID organizationId);

	Optional<Partner> findByOrganizationIdAndCode(UUID organizationId, String code);

	boolean existsByOrganizationIdAndCodeIgnoreCase(UUID organizationId, String code);
}
