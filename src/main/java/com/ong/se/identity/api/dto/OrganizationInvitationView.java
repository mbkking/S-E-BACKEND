package com.ong.se.identity.api.dto;

import java.time.Instant;
import java.util.UUID;

public record OrganizationInvitationView(UUID id, UUID organizationId, String email, UUID roleId, String roleCode,
		String status, Instant expiresAt, Instant createdAt, Instant acceptedAt, Instant revokedAt, String note,
		String invitationToken) {}
