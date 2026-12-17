// Classe Java RegionRepository du backend S&E.
package com.ong.se.reference.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.reference.domain.Region;

public interface RegionRepository extends JpaRepository<Region, UUID> {

	Optional<Region> findByCode(String code);

	Page<Region> findByActive(boolean active, Pageable pageable);

	Page<Region> findByCountryId(UUID countryId, Pageable pageable);

	Page<Region> findByCountryIdAndActive(UUID countryId, boolean active, Pageable pageable);
}
