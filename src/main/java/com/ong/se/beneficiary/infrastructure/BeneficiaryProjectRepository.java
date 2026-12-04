// Repository JPA BeneficiaryProject du module M8.
package com.ong.se.beneficiary.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.beneficiary.domain.BeneficiaryProject;
public interface BeneficiaryProjectRepository extends JpaRepository<BeneficiaryProject, UUID> { Optional<BeneficiaryProject> findByBeneficiaryIdAndProjectId(UUID beneficiaryId, UUID projectId); List<BeneficiaryProject> findByBeneficiaryId(UUID beneficiaryId); }
