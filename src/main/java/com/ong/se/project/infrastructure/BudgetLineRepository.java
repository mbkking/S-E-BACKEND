// Repository JPA des lignes budgetaires (A2.10 MVP).
package com.ong.se.project.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.project.domain.BudgetLine;
public interface BudgetLineRepository extends JpaRepository<BudgetLine, UUID> {
    List<BudgetLine> findByProjectIdOrderByCodeAsc(UUID projectId);
    boolean existsByProjectIdAndCodeIgnoreCase(UUID projectId, String code);
}
