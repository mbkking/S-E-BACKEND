// DTO RecommendationImplementRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.util.List;
import java.util.UUID;

public record RecommendationImplementRequest(String comment, List<UUID> evidenceDocumentIds) {
}
