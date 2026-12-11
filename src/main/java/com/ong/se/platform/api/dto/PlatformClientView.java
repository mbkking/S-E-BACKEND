package com.ong.se.platform.api.dto;
import java.time.Instant; import java.util.UUID;
public record PlatformClientView(UUID id, UUID organizationId, String organizationCode, String displayName, String contactEmail, String status, Instant provisionedAt) {}
