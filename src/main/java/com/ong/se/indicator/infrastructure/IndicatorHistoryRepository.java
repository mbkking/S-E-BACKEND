// Repository JPA IndicatorHistory du module M3.
package com.ong.se.indicator.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.indicator.domain.IndicatorHistory;

public interface IndicatorHistoryRepository extends JpaRepository<IndicatorHistory, UUID> {

	List<IndicatorHistory> findByIndicatorIdOrderByOccurredAtDesc(UUID indicatorId);
}
