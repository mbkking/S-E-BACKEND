// Repository JPA Logframe du module M2.
package com.ong.se.logframe.infrastructure;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.logframe.domain.Logframe;
import com.ong.se.logframe.domain.LogframeStatus;

public interface LogframeRepository extends JpaRepository<Logframe, UUID> {

	List<Logframe> findByProjectIdOrderByVersionNumberDesc(UUID projectId);

	Optional<Logframe> findByProjectIdAndVersionNumber(UUID projectId, int versionNumber);

	Optional<Logframe> findTopByProjectIdOrderByVersionNumberDesc(UUID projectId);

	List<Logframe> findByProjectIdAndStatusIn(UUID projectId, Collection<LogframeStatus> statuses);

	boolean existsByProjectIdAndStatusIn(UUID projectId, Collection<LogframeStatus> statuses);
}
