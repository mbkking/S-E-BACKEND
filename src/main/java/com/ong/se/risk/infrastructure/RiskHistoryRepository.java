// Repository JPA RiskHistory du module M9.
package com.ong.se.risk.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.risk.domain.RiskHistory;
import com.ong.se.risk.domain.RiskHistorySubjectType;

public interface RiskHistoryRepository extends JpaRepository<RiskHistory, UUID> {

    List<RiskHistory> findByOrganizationIdAndSubjectTypeAndSubjectIdOrderByOccurredAtDesc(
            UUID organizationId, RiskHistorySubjectType subjectType, UUID subjectId);
}
