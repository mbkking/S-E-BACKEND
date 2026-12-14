// Repository JPA Payment d'une depense (M11, lot 2).
package com.ong.se.finance.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.finance.domain.ExpenseRecords.Payment;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

	Optional<Payment> findFirstByExpenseIdOrderByCreatedAtDesc(UUID expenseId);
}
