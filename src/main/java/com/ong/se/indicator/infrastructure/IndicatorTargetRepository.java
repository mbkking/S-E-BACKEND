// Repository JPA IndicatorTarget du module M3.
package com.ong.se.indicator.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.indicator.domain.IndicatorTarget;

public interface IndicatorTargetRepository extends JpaRepository<IndicatorTarget, UUID> {

	List<IndicatorTarget> findByIndicatorIdOrderByPeriodStartAsc(UUID indicatorId);

	List<IndicatorTarget> findByIndicatorIdInOrderByPeriodStartAsc(Collection<UUID> indicatorIds);

	List<IndicatorTarget> findByIndicatorId(UUID indicatorId);

	boolean existsByDisaggregationId(UUID disaggregationId);
}
