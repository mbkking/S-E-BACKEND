// Repository JPA DuplicateCase du module M8.
package com.ong.se.beneficiary.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.beneficiary.domain.DuplicateCase;
import com.ong.se.beneficiary.domain.DuplicateCaseStatus;

public interface DuplicateCaseRepository extends JpaRepository<DuplicateCase, UUID>, JpaSpecificationExecutor<DuplicateCase> {

    Page<DuplicateCase> findByOrganizationIdAndStatus(UUID organizationId, DuplicateCaseStatus status, Pageable pageable);

    List<DuplicateCase> findByOrganizationIdAndStatus(UUID organizationId, DuplicateCaseStatus status);

    Optional<DuplicateCase> findFirstByOrganizationIdAndStatusAndBeneficiaryIdAndCandidateId(
            UUID organizationId, DuplicateCaseStatus status, UUID beneficiaryId, UUID candidateId);

    Optional<DuplicateCase> findFirstByOrganizationIdAndStatusAndCandidateIdAndBeneficiaryId(
            UUID organizationId, DuplicateCaseStatus status, UUID candidateId, UUID beneficiaryId);

    @Query("select c from DuplicateCase c where c.status = :status and (c.beneficiary.id = :beneficiaryId or c.candidate.id = :beneficiaryId)")
    List<DuplicateCase> findOpenCasesInvolving(@Param("beneficiaryId") UUID beneficiaryId,
            @Param("status") DuplicateCaseStatus status);
}
