// Repository JPA IndicatorDisaggregation du module M3.
package com.ong.se.indicator.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.indicator.domain.IndicatorDisaggregation;
public interface IndicatorDisaggregationRepository extends JpaRepository<IndicatorDisaggregation, UUID> {
 List<IndicatorDisaggregation> findByIndicatorId(UUID indicatorId);
}
