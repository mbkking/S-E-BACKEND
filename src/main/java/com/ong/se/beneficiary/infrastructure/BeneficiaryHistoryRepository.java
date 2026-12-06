// Repository JPA BeneficiaryHistory du module M8.
package com.ong.se.beneficiary.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.beneficiary.domain.BeneficiaryHistory;
import com.ong.se.beneficiary.domain.BeneficiaryHistorySubjectType;

public interface BeneficiaryHistoryRepository extends JpaRepository<BeneficiaryHistory, UUID> {

    List<BeneficiaryHistory> findBySubjectTypeAndSubjectIdOrderByOccurredAtDesc(
            BeneficiaryHistorySubjectType subjectType, UUID subjectId);

    List<BeneficiaryHistory> findByOrganizationIdAndSubjectTypeAndSubjectIdOrderByOccurredAtDesc(
            UUID organizationId, BeneficiaryHistorySubjectType subjectType, UUID subjectId);
}
