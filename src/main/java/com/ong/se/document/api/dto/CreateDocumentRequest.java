// DTO CreateDocumentRequest du module M10.
package com.ong.se.document.api.dto;
import java.util.UUID;
import jakarta.validation.constraints.NotBlank; import jakarta.validation.constraints.NotNull;
public record CreateDocumentRequest(UUID projectId, @NotBlank String title, String category, String confidentiality, String relatedEntityType, UUID relatedEntityId, @NotBlank String fileName, @NotBlank String contentType, @NotNull Long sizeBytes) {}
