// DTO UploadInitResponse du module M10.
package com.ong.se.document.api.dto;
import java.util.UUID;
public record UploadInitResponse(UUID documentId, UUID versionId, String uploadSessionId, String uploadUrl) {}
