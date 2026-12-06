// Repository JPA BeneficiaryProject du module M8.
package com.ong.se.beneficiary.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.beneficiary.domain.BeneficiaryProject;
import com.ong.se.beneficiary.domain.EnrollmentStatus;

public interface BeneficiaryProjectRepository extends JpaRepository<BeneficiaryProject, UUID> {

    Optional<BeneficiaryProject> findByBeneficiaryIdAndProjectId(UUID beneficiaryId, UUID projectId);

    Optional<BeneficiaryProject> findByIdAndBeneficiaryId(UUID id, UUID beneficiaryId);

    List<BeneficiaryProject> findByBeneficiaryId(UUID beneficiaryId);

    List<BeneficiaryProject> findByBeneficiaryIdAndStatus(UUID beneficiaryId, EnrollmentStatus status);

    List<BeneficiaryProject> findByBeneficiaryIdOrderByRegisteredAtDesc(UUID beneficiaryId);

    List<BeneficiaryProject> findByProjectIdAndStatus(UUID projectId, EnrollmentStatus status);

    boolean existsByBeneficiaryIdAndProjectIdAndStatus(UUID beneficiaryId, UUID projectId, EnrollmentStatus status);
}
