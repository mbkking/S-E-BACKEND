// DTO LogframeView du module M2.
package com.ong.se.logframe.api.dto;
import java.time.Instant; import java.util.List; import java.util.UUID;
public record LogframeView(UUID id, UUID projectId, int versionNumber, String status, String title, String description,
 UUID createdBy, Instant publishedAt, UUID publishedBy, Instant createdAt, Instant updatedAt, List<ResultView> results) {
 public record ResultView(UUID id, UUID parentResultId, String level, String code, String title, String description, int sortOrder,
  java.util.Set<UUID> activityIds, java.util.Set<UUID> indicatorIds, java.util.Set<UUID> riskIds) {}
}
