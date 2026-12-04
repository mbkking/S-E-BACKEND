// Repository JPA Household du module M8.
package com.ong.se.beneficiary.infrastructure;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.ong.se.beneficiary.domain.Household;
public interface HouseholdRepository extends JpaRepository<Household, UUID>, JpaSpecificationExecutor<Household> {}
