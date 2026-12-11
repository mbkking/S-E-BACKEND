// Repository JPA des periodes comptables (M11).
package com.ong.se.finance.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.finance.domain.FiscalPeriod;

public interface FiscalPeriodRepository extends JpaRepository<FiscalPeriod, UUID> {

	List<FiscalPeriod> findByOrganizationIdOrderByYearDescMonthDesc(UUID organizationId);

	Optional<FiscalPeriod> findByOrganizationIdAndYearAndMonth(UUID organizationId, short year, short month);

	/** Un mois cloture existe-t-il apres ce mois (meme annee ou annees suivantes) ? */
	@Query("""
			select count(p) > 0 from FiscalPeriod p
			where p.organizationId = :org and p.status = com.ong.se.finance.domain.FiscalPeriod.Status.CLOSED
			  and (p.year > :year or (p.year = :year and p.month > :month))
			""")
	boolean existsClosedAfter(@Param("org") UUID organizationId, @Param("year") short year, @Param("month") short month);
}
