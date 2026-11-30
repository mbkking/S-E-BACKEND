package com.ong.se.reference.infrastructure.persistence;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.reference.domain.Region;

public interface RegionRepository extends JpaRepository<Region, UUID> {

	Optional<Region> findByCode(String code);
}
