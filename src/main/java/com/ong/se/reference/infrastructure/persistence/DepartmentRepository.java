package com.ong.se.reference.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.reference.domain.Department;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

	List<Department> findByRegionId(UUID regionId);

	Optional<Department> findByRegionIdAndCode(UUID regionId, String code);
}
