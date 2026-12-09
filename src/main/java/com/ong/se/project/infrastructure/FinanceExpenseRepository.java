// Repository JPA FinanceExpense du module M1 Projets et programmes (chaine financiere lot 5A).
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.project.domain.FinanceExpense;

public interface FinanceExpenseRepository extends JpaRepository<FinanceExpense, UUID> {
	List<FinanceExpense> findByProjectIdOrderByDateDesc(UUID projectId);
	Optional<FinanceExpense> findByIdAndProjectId(UUID id, UUID projectId);
	List<FinanceExpense> findByLineIdAndStatusNot(UUID lineId, String status);
}
