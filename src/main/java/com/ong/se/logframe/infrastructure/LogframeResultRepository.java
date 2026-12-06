// Repository JPA LogframeResult du module M2.
package com.ong.se.logframe.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.logframe.domain.LogframeResult;

public interface LogframeResultRepository extends JpaRepository<LogframeResult, UUID> {

	List<LogframeResult> findByLogframeIdOrderBySortOrderAscCreatedAtAsc(UUID logframeId);

	List<LogframeResult> findByParentResultIdOrderBySortOrderAscCreatedAtAsc(UUID parentResultId);

	Optional<LogframeResult> findByIdAndLogframeId(UUID id, UUID logframeId);
}
