// Repository JPA Delivery d'une depense (M11, lot 2).
package com.ong.se.finance.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.finance.domain.ExpenseRecords.Delivery;

public interface DeliveryRepository extends JpaRepository<Delivery, UUID> {

	List<Delivery> findByExpenseIdOrderByCreatedAtAsc(UUID expenseId);
}
