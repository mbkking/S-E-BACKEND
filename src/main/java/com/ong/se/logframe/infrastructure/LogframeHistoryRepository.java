// Repository JPA LogframeHistory du module M2.
package com.ong.se.logframe.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.logframe.domain.LogframeHistory;

public interface LogframeHistoryRepository extends JpaRepository<LogframeHistory, UUID> {

	List<LogframeHistory> findByLogframeIdOrderByOccurredAtDesc(UUID logframeId);

	List<LogframeHistory> findByResultIdOrderByOccurredAtDesc(UUID resultId);
}
