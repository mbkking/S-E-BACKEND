// Repository JPA des depenses (M11, lot 2).
package com.ong.se.finance.infrastructure;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.finance.domain.Expense;

public interface ExpenseRepository extends JpaRepository<Expense, UUID>, JpaSpecificationExecutor<Expense> {

	/** Avances du demandeur encore ouvertes (blocage d'une nouvelle avance). */
	long countByRequestedByAndKindAndStatusIn(UUID requestedBy, Expense.Kind kind, Collection<Expense.Status> statuses);

	/** Petites depenses recentes du demandeur sur la ligne (detection du fractionnement). */
	List<Expense> findByRequestedByAndBudgetLineIdAndKindAndCreatedAtAfter(UUID requestedBy, UUID budgetLineId,
			Expense.Kind kind, Instant after);
}
