package com.ong.se.reference.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.reference.domain.Village;

public interface VillageRepository extends JpaRepository<Village, UUID> {

	List<Village> findByCommuneId(UUID communeId);

	Optional<Village> findByCommuneIdAndCode(UUID communeId, String code);
}
