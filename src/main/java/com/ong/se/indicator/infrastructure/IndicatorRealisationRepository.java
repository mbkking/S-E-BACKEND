// Repository JPA IndicatorRealisation du module M3.
package com.ong.se.indicator.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import com.ong.se.indicator.domain.IndicatorRealisation;
import com.ong.se.indicator.domain.IndicatorRealisationStatus;

public interface IndicatorRealisationRepository
		extends JpaRepository<IndicatorRealisation, UUID>, JpaSpecificationExecutor<IndicatorRealisation> {

	Page<IndicatorRealisation> findByIndicatorId(UUID indicatorId, Pageable pageable);

	List<IndicatorRealisation> findByIndicatorId(UUID indicatorId);

	List<IndicatorRealisation> findByIndicatorIdAndStatus(UUID indicatorId, IndicatorRealisationStatus status);

	List<IndicatorRealisation> findByIndicatorIdInAndStatus(Collection<UUID> indicatorIds,
			IndicatorRealisationStatus status);

	boolean existsByDisaggregationId(UUID disaggregationId);
}
