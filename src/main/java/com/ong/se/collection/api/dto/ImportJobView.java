// DTO ImportJobView du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.List; import java.util.UUID;
public record ImportJobView(UUID id, String filename, UUID formId, UUID projectId, String status,
 int totalRows, int importedRows, int duplicateRows, int errorRows, List<ImportErrorItem> errors,
 boolean duplicateFile, Instant createdAt, Instant finishedAt) {}
