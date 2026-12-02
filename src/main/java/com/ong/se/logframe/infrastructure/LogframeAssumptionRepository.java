// Repository JPA LogframeAssumption du module M2.
package com.ong.se.logframe.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.logframe.domain.LogframeAssumption;
public interface LogframeAssumptionRepository extends JpaRepository<LogframeAssumption, UUID> {
 List<LogframeAssumption> findByResultIdOrderByCreatedAtAsc(UUID resultId);
 Optional<LogframeAssumption> findByIdAndResultId(UUID id, UUID resultId);
}
