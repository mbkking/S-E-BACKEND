// Repository JPA Indicator du module M3.
package com.ong.se.indicator.infrastructure;
import java.util.Collection; import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository; import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import com.ong.se.indicator.domain.Indicator;
public interface IndicatorRepository extends JpaRepository<Indicator, UUID>, JpaSpecificationExecutor<Indicator> {
 Optional<Indicator> findByProjectIdAndCode(UUID projectId, String code);
    List<Indicator> findByProjectId(UUID projectId);
    List<Indicator> findByProjectIdIn(Collection<UUID> projectIds);
}
