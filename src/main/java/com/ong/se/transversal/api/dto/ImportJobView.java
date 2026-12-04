// DTO ImportJobView du module M11.
package com.ong.se.transversal.api.dto;
import java.time.Instant; import java.util.UUID;
public record ImportJobView(UUID id, String importType, String status, String fileName, int totalRows, int acceptedRows, int rejectedRows, int warningRows, Instant createdAt, Instant completedAt) {}
