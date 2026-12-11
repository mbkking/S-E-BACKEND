// DTO MetadataRequest du module M10.
package com.ong.se.document.api.dto;
import java.util.List; import java.util.UUID;
public record MetadataRequest(String title, String category, String confidentiality, String relatedEntityType, UUID relatedEntityId, String description, List<String> tags) {
	public MetadataRequest(String title, String category, String confidentiality, String relatedEntityType, UUID relatedEntityId) {
		this(title, category, confidentiality, relatedEntityType, relatedEntityId, null, null);
	}
}
