// DTO FormListItem du module M4.
package com.ong.se.collection.api.dto;
import java.util.UUID;
public record FormListItem(UUID id, UUID projectId, String code, String title, String status, Integer publishedVersionNumber) {}
