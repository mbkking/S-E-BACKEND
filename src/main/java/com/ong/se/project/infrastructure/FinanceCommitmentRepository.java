// Repository JPA FinanceCommitment du module M1 Projets et programmes (chaine financiere lot 5A).
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.project.domain.FinanceCommitment;

public interface FinanceCommitmentRepository extends JpaRepository<FinanceCommitment, UUID> {
	List<FinanceCommitment> findByProjectIdOrderByDateDesc(UUID projectId);
	Optional<FinanceCommitment> findByIdAndProjectId(UUID id, UUID projectId);
	List<FinanceCommitment> findByLineIdAndStatusNot(UUID lineId, String status);
}
