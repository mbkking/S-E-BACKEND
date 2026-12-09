// Repository JPA FinanceEvent du module M1 Projets et programmes (chaine financiere lot 5A).
package com.ong.se.project.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.project.domain.FinanceEvent;

public interface FinanceEventRepository extends JpaRepository<FinanceEvent, UUID> {
	List<FinanceEvent> findByProjectIdAndEntityTypeAndEntityIdOrderByOccurredAtDesc(UUID projectId, String entityType,
			UUID entityId);
}
