// Repository JPA FinanceReallocation du module M1 Projets et programmes (chaine financiere lot 5A).
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.project.domain.FinanceReallocation;

public interface FinanceReallocationRepository extends JpaRepository<FinanceReallocation, UUID> {
	List<FinanceReallocation> findByProjectIdOrderByCreatedAtDesc(UUID projectId);
}
