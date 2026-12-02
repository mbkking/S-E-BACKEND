// Repository JPA Logframe du module M2.
package com.ong.se.logframe.infrastructure;
import java.util.List; import java.util.Optional; import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import com.ong.se.logframe.domain.Logframe;
public interface LogframeRepository extends JpaRepository<Logframe, UUID> {
 List<Logframe> findByProjectIdOrderByVersionNumberDesc(UUID projectId);
 Optional<Logframe> findByProjectIdAndVersionNumber(UUID projectId, int versionNumber);
 Optional<Logframe> findTopByProjectIdOrderByVersionNumberDesc(UUID projectId);
}
