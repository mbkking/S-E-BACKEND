// Repository JPA Intervention du module M8.
package com.ong.se.beneficiary.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.beneficiary.domain.Intervention;
import com.ong.se.beneficiary.domain.InterventionStatus;

public interface InterventionRepository extends JpaRepository<Intervention, UUID>, JpaSpecificationExecutor<Intervention> {

    List<Intervention> findByBeneficiaryId(UUID beneficiaryId);

    List<Intervention> findByBeneficiaryIdOrderByOccurredAtDesc(UUID beneficiaryId);

    List<Intervention> findByHouseholdId(UUID householdId);

    List<Intervention> findByProjectId(UUID projectId);

    List<Intervention> findByStatus(InterventionStatus status);
}
