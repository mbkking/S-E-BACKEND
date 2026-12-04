// DTO MetadataRequest du module M10.
package com.ong.se.document.api.dto;
import java.util.UUID;
public record MetadataRequest(String title, String category, String confidentiality, String relatedEntityType, UUID relatedEntityId) {}
