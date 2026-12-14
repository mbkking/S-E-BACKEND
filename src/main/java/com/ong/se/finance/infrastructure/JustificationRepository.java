// Repository JPA Justification d'une depense (M11, lot 2).
package com.ong.se.finance.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.finance.domain.ExpenseRecords.Justification;

public interface JustificationRepository extends JpaRepository<Justification, UUID> {

	Optional<Justification> findByExpenseId(UUID expenseId);
}
