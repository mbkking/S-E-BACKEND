// Classe Java DepartmentRepository du backend S&E.
package com.ong.se.reference.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.reference.domain.Department;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

	List<Department> findByRegionId(UUID regionId);

	Page<Department> findByRegionId(UUID regionId, Pageable pageable);

	Page<Department> findByRegionIdAndActive(UUID regionId, boolean active, Pageable pageable);

	Page<Department> findByActive(boolean active, Pageable pageable);

	Optional<Department> findByRegionIdAndCode(UUID regionId, String code);

	Optional<Department> findByCode(String code);
}
