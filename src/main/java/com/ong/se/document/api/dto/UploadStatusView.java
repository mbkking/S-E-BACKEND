// DTO applicatif du module documents.
package com.ong.se.document.api.dto;

import java.util.UUID;

public record UploadStatusView(UUID documentId, UUID versionId, int versionNumber, boolean finalized, boolean hasContent, long uploadedBytes, long expectedSizeBytes, String documentStatus, String antivirusStatus) {
}
