// Repository JPA FinanceConvention du module M1 Projets et programmes (chaine financiere lot 5A).
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.project.domain.FinanceConvention;

public interface FinanceConventionRepository extends JpaRepository<FinanceConvention, UUID> {
	List<FinanceConvention> findByProjectIdOrderByAgreementRefAsc(UUID projectId);
	Optional<FinanceConvention> findByIdAndProjectId(UUID id, UUID projectId);
	Optional<FinanceConvention> findByProjectIdAndDonorId(UUID projectId, UUID donorId);
	boolean existsByProjectIdAndDonorId(UUID projectId, UUID donorId);
}
