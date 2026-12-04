// DTO applicatif partage projet (A1.2 MVP).
package com.ong.se.project.api.dto;
import java.time.Instant; import java.util.UUID;
public record ProjectShareView(UUID id, UUID projectId, UUID userId, String userEmail, boolean readOnly, Instant expiresAt, Instant revokedAt, Instant createdAt) {}
