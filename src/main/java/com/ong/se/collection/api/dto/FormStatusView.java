// DTO FormStatusView du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.UUID;
public record FormStatusView(UUID id, String status, Integer publishedVersionNumber, UUID publishedVersionId, Instant expiresAt, String lifecycleReason) {}
