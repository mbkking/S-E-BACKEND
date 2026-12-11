package com.ong.se.logframe.infrastructure;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.logframe.domain.LogframeCausalLink;

public interface LogframeCausalLinkRepository extends JpaRepository<LogframeCausalLink, UUID> {

    List<LogframeCausalLink> findByLogframeIdOrderByCreatedAtAsc(UUID logframeId);

    List<LogframeCausalLink> findBySourceResultIdOrderByCreatedAtAsc(UUID sourceResultId);

    Optional<LogframeCausalLink> findByIdAndSourceResultId(UUID id, UUID sourceResultId);

    boolean existsBySourceResultIdAndTargetResultIdAndLinkType(UUID sourceResultId, UUID targetResultId, String linkType);
}
