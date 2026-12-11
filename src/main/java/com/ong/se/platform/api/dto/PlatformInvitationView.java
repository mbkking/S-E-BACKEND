package com.ong.se.platform.api.dto;
import java.time.Instant; import java.util.UUID;
public record PlatformInvitationView(UUID id, String email, String status, Instant expiresAt, Instant createdAt, Instant acceptedAt, Instant revokedAt, String note, String invitationToken) {}
