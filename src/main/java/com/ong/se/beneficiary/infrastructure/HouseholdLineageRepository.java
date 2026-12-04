// Repository JPA HouseholdLineage (A2.8).
package com.ong.se.beneficiary.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.beneficiary.domain.HouseholdLineage;
public interface HouseholdLineageRepository extends JpaRepository<HouseholdLineage, UUID> {
 List<HouseholdLineage> findBySourceHouseholdIdOrTargetHouseholdIdOrderByCreatedAtDesc(UUID sourceHouseholdId, UUID targetHouseholdId);
}
