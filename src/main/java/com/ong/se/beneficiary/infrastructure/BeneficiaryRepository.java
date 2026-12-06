// Repository JPA Beneficiary du module M8.
package com.ong.se.beneficiary.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.beneficiary.domain.Beneficiary;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, UUID>, JpaSpecificationExecutor<Beneficiary> {

    List<Beneficiary> findByOrganizationId(UUID organizationId);

    /**
     * Contributions individuelles au comptage unique : inscriptions actives et
     * interventions validees. Le DISTINCT est assure par le union cote service
     * sur les identifiants ; aucune somme d interventions n est utilisee.
     */
    @Query(value = """
            SELECT bp.beneficiary_id AS beneficiary_id, bp.direct_indirect AS direct_indirect,
                   bp.zone_id AS zone_id, b.village_id AS village_id
            FROM beneficiary_projects bp
            JOIN beneficiaries b ON b.id = bp.beneficiary_id
            WHERE bp.status = 'ACTIVE'
              AND b.status <> 'MERGED'
              AND b.organization_id = :organizationId
              AND (CAST(:projectId AS uuid) IS NULL OR bp.project_id = CAST(:projectId AS uuid))
              AND (CAST(:fromDate AS date) IS NULL OR bp.registered_at::date >= CAST(:fromDate AS date))
              AND (CAST(:toDate AS date) IS NULL OR bp.registered_at::date <= CAST(:toDate AS date))
            UNION
            SELECT i.beneficiary_id, i.direct_indirect, i.zone_id, b.village_id
            FROM interventions i
            JOIN beneficiaries b ON b.id = i.beneficiary_id
            WHERE i.status = 'VALIDATED'
              AND b.status <> 'MERGED'
              AND b.organization_id = :organizationId
              AND (CAST(:projectId AS uuid) IS NULL OR i.project_id = CAST(:projectId AS uuid))
              AND (CAST(:fromDate AS date) IS NULL OR i.occurred_at >= CAST(:fromDate AS date))
              AND (CAST(:toDate AS date) IS NULL OR i.occurred_at <= CAST(:toDate AS date))
            """, nativeQuery = true)
    List<Object[]> findIndividualContributions(@Param("organizationId") UUID organizationId,
            @Param("projectId") UUID projectId, @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    /**
     * Membres actifs des menages ayant une intervention validee. Les membres
     * sont comptes comme beneficiaires indirects du menage, puis dedupliques
     * avec les contributions individuelles.
     */
    @Query(value = """
            SELECT i.household_id AS household_id, hm.beneficiary_id AS beneficiary_id,
                   i.zone_id AS zone_id, h.village_id AS village_id
            FROM interventions i
            JOIN households h ON h.id = i.household_id
            JOIN household_members hm ON hm.household_id = i.household_id AND hm.active = TRUE
            JOIN beneficiaries b ON b.id = hm.beneficiary_id AND b.status <> 'MERGED'
            WHERE i.status = 'VALIDATED'
              AND h.organization_id = :organizationId
              AND (CAST(:projectId AS uuid) IS NULL OR i.project_id = CAST(:projectId AS uuid))
              AND (CAST(:fromDate AS date) IS NULL OR i.occurred_at >= CAST(:fromDate AS date))
              AND (CAST(:toDate AS date) IS NULL OR i.occurred_at <= CAST(:toDate AS date))
            """, nativeQuery = true)
    List<Object[]> findHouseholdMemberContributions(@Param("organizationId") UUID organizationId,
            @Param("projectId") UUID projectId, @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);

    @Query(value = """
            SELECT DISTINCT i.household_id
            FROM interventions i
            JOIN households h ON h.id = i.household_id
            WHERE i.status = 'VALIDATED'
              AND h.organization_id = :organizationId
              AND (CAST(:projectId AS uuid) IS NULL OR i.project_id = CAST(:projectId AS uuid))
              AND (CAST(:fromDate AS date) IS NULL OR i.occurred_at >= CAST(:fromDate AS date))
              AND (CAST(:toDate AS date) IS NULL OR i.occurred_at <= CAST(:toDate AS date))
            """, nativeQuery = true)
    List<UUID> findValidatedHouseholdIds(@Param("organizationId") UUID organizationId,
            @Param("projectId") UUID projectId, @Param("fromDate") LocalDate fromDate,
            @Param("toDate") LocalDate toDate);
}
