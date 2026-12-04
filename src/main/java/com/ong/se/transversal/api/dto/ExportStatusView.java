// DTO ExportStatusView du module M11.
package com.ong.se.transversal.api.dto;
import java.time.Instant; import java.util.UUID;
public record ExportStatusView(UUID jobId, String status, String downloadUrl, Instant completedAt, String errorMessage) {}
