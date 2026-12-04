// DTO VersionView du module M10.
package com.ong.se.document.api.dto;
import java.time.Instant; import java.util.UUID;
public record VersionView(UUID id, int versionNumber, String fileName, String contentType, long sizeBytes, String sha256, boolean finalized, String antivirusStatus, Instant createdAt) {}
