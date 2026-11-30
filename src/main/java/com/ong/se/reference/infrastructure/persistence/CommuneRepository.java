package com.ong.se.reference.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.reference.domain.Commune;

public interface CommuneRepository extends JpaRepository<Commune, UUID> {

	List<Commune> findByDepartmentId(UUID departmentId);

	Optional<Commune> findByDepartmentIdAndCode(UUID departmentId, String code);
}
