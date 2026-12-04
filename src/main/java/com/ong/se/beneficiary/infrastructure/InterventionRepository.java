// Repository JPA Intervention du module M8.
package com.ong.se.beneficiary.infrastructure;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.ong.se.beneficiary.domain.Intervention;
public interface InterventionRepository extends JpaRepository<Intervention, UUID>, JpaSpecificationExecutor<Intervention> {
    @Query("select count(distinct i.beneficiary.id) from Intervention i where i.project.id = :projectId and i.beneficiary is not null")
    long countDistinctBeneficiariesByProjectId(@Param("projectId") UUID projectId);
}
