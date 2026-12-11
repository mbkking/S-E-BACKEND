// Repository JPA des periodes comptables (M11).
package com.ong.se.finance.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.finance.domain.FiscalPeriod;

public interface FiscalPeriodRepository extends JpaRepository<FiscalPeriod, UUID> {

	List<FiscalPeriod> findByOrganizationIdOrderByYearDescMonthDesc(UUID organizationId);

	Optional<FiscalPeriod> findByOrganizationIdAndYearAndMonth(UUID organizationId, short year, short month);
}
