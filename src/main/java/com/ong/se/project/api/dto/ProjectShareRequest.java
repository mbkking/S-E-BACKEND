// DTO applicatif partage projet (A1.2 MVP).
package com.ong.se.project.api.dto;
import java.time.Instant; import java.util.UUID;
public record ProjectShareRequest(UUID userId, Instant expiresAt) {}
