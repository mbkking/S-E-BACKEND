package com.ong.se.transversal.infrastructure;

import java.util.Optional;
import java.time.Instant;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.ong.se.transversal.domain.Notification;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

	Page<Notification> findByRecipientUserIdOrderByCreatedAtDesc(UUID recipientUserId, Pageable pageable);

	Page<Notification> findByRecipientUserIdAndReadAtIsNullOrderByCreatedAtDesc(UUID recipientUserId, Pageable pageable);

	Optional<Notification> findByIdAndRecipientUserId(UUID id, UUID recipientUserId);

	long countByRecipientUserIdAndReadAtIsNull(UUID recipientUserId);

	@Modifying
	@Query("update Notification n set n.readAt = CURRENT_TIMESTAMP where n.recipientUserId = :userId and n.readAt is null")
	int markAllRead(@Param("userId") UUID userId);

	boolean existsByRecipientUserIdAndTypeAndResourceIdAndCreatedAtAfter(UUID recipientUserId, String type, UUID resourceId, Instant createdAt);
}
