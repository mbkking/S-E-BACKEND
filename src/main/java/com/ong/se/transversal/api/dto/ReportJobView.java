// DTO ReportJobView du module M11.
package com.ong.se.transversal.api.dto;
import java.time.Instant; import java.util.List; import java.util.UUID;
public record ReportJobView(UUID id, String type, UUID projectId, String format, String status, String workflowStatus, String fileName, String downloadUrl, Instant publishedAt, Instant extractionDate, Instant createdAt, Instant completedAt, String errorMessage, String reviewComment, String templateCode, List<String> sections, UUID requestedBy, UUID reviewedBy) {
	public ReportJobView(UUID id, String type, UUID projectId, String format, String status, String workflowStatus, String fileName, String downloadUrl, Instant publishedAt, Instant extractionDate, Instant createdAt, Instant completedAt, String errorMessage, String reviewComment, String templateCode, List<String> sections) {
		this(id, type, projectId, format, status, workflowStatus, fileName, downloadUrl, publishedAt, extractionDate, createdAt, completedAt, errorMessage, reviewComment, templateCode, sections, null, null);
	}
	public ReportJobView(UUID id, String type, UUID projectId, String format, String status, String workflowStatus, String fileName, String downloadUrl, Instant publishedAt, Instant extractionDate, Instant createdAt, Instant completedAt, String errorMessage, String reviewComment) {
		this(id, type, projectId, format, status, workflowStatus, fileName, downloadUrl, publishedAt, extractionDate, createdAt, completedAt, errorMessage, reviewComment, null, List.of(), null, null);
	}
}
