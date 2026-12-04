// DTO applicatif delegation (A2.6 MVP).
package com.ong.se.identity.api.dto;
import java.time.Instant; import java.util.UUID;
public record ApprovalDelegationView(UUID id, UUID delegatorUserId, UUID delegateUserId, UUID projectId, String moduleCode, Instant startsAt, Instant endsAt, String reason, Instant revokedAt, Instant createdAt) {}
