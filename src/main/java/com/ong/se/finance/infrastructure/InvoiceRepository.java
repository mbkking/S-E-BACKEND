// Repository JPA Invoice d'une depense (M11, lot 2).
package com.ong.se.finance.infrastructure;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.finance.domain.ExpenseRecords.Invoice;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {

	Optional<Invoice> findFirstByExpenseIdOrderByCreatedAtDesc(UUID expenseId);
}
