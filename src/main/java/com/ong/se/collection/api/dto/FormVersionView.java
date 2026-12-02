// DTO FormVersionView du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.UUID;
public record FormVersionView(UUID id, UUID formId, int versionNumber, String schemaJson, Instant publishedAt, UUID publishedBy) {}
