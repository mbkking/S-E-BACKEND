// Repository JPA Sector du module M1 Projets et programmes (B26).
package com.ong.se.project.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.project.domain.Sector;

public interface SectorRepository extends JpaRepository<Sector, UUID>, JpaSpecificationExecutor<Sector> {

	List<Sector> findByOrganizationIdAndIdIn(UUID organizationId, Collection<UUID> ids);

	Optional<Sector> findByIdAndOrganizationId(UUID id, UUID organizationId);

	Optional<Sector> findByOrganizationIdAndCode(UUID organizationId, String code);

	boolean existsByOrganizationIdAndCodeIgnoreCase(UUID organizationId, String code);
}
