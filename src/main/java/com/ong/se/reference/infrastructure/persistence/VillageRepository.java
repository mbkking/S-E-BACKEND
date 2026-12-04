// Classe Java VillageRepository du backend S&E.
package com.ong.se.reference.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.reference.domain.Village;

public interface VillageRepository extends JpaRepository<Village, UUID> {

	List<Village> findByCommuneId(UUID communeId);

	Page<Village> findByCommuneId(UUID communeId, Pageable pageable);

	Page<Village> findByCommuneIdAndActive(UUID communeId, boolean active, Pageable pageable);

	Page<Village> findByActive(boolean active, Pageable pageable);

	Optional<Village> findByCommuneIdAndCode(UUID communeId, String code);

	Optional<Village> findByCode(String code);
}
