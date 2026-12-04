// Classe Java CommuneRepository du backend S&E.
package com.ong.se.reference.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.reference.domain.Commune;

public interface CommuneRepository extends JpaRepository<Commune, UUID> {

	List<Commune> findByDepartmentId(UUID departmentId);

	Page<Commune> findByDepartmentId(UUID departmentId, Pageable pageable);

	Page<Commune> findByDepartmentIdAndActive(UUID departmentId, boolean active, Pageable pageable);

	Page<Commune> findByActive(boolean active, Pageable pageable);

	Optional<Commune> findByDepartmentIdAndCode(UUID departmentId, String code);

	Optional<Commune> findByCode(String code);
}
