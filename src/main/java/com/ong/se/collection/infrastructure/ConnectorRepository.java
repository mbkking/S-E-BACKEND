// Repository JPA des connecteurs de collecte (M4, B43).
package com.ong.se.collection.infrastructure;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.ong.se.collection.domain.ConnectorEntity;

public interface ConnectorRepository extends JpaRepository<ConnectorEntity, UUID> {

    List<ConnectorEntity> findByProjectIdOrderByCreatedAtDesc(UUID projectId);

    List<ConnectorEntity> findByActiveTrueAndAutoSyncTrue();
}
