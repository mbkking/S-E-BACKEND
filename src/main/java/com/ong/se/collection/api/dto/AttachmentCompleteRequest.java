// DTO AttachmentCompleteRequest du module M4.
package com.ong.se.collection.api.dto;
import jakarta.validation.constraints.Size;
public record AttachmentCompleteRequest(@Size(max=64) String sha256, Long sizeBytes) {}
