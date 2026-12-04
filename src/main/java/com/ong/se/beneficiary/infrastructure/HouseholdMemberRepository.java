// Repository JPA HouseholdMember du module M8.
package com.ong.se.beneficiary.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.beneficiary.domain.HouseholdMember;
public interface HouseholdMemberRepository extends JpaRepository<HouseholdMember, UUID> { List<HouseholdMember> findByHouseholdId(UUID householdId); List<HouseholdMember> findByBeneficiaryId(UUID beneficiaryId); }
