// Repository JPA IndicatorRealisation du module M3.
package com.ong.se.indicator.infrastructure;
import java.util.List; import java.util.UUID;
import org.springframework.data.domain.Page; import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.indicator.domain.IndicatorRealisation; import com.ong.se.indicator.domain.IndicatorRealisationStatus;
public interface IndicatorRealisationRepository extends JpaRepository<IndicatorRealisation, UUID> {
 Page<IndicatorRealisation> findByIndicatorId(UUID indicatorId, Pageable pageable);
    java.util.List<IndicatorRealisation> findByIndicatorId(UUID indicatorId);
 List<IndicatorRealisation> findByIndicatorIdAndStatus(UUID indicatorId, IndicatorRealisationStatus status);
}
