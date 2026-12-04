// DTO ExportJobView du module M6.
package com.ong.se.dashboard.api.dto;
import java.time.Instant;
import java.util.UUID;
public record ExportJobView(UUID id, String status, String format, String fileName, String downloadUrl, String errorMessage, Instant createdAt, Instant completedAt) {}
