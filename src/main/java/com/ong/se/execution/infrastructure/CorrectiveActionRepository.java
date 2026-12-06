// Repository JPA CorrectiveAction du module M5.
package com.ong.se.execution.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.execution.domain.CorrectiveAction;

public interface CorrectiveActionRepository extends JpaRepository<CorrectiveAction, UUID>, JpaSpecificationExecutor<CorrectiveAction> {
    List<CorrectiveAction> findByActivityId(UUID activityId);
    List<CorrectiveAction> findByProjectId(UUID projectId);
}
