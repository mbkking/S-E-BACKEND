// DTO RecommendationVerifyRequest du module M7.
package com.ong.se.evaluation.api.dto;

import java.util.List;
import java.util.UUID;

public record RecommendationVerifyRequest(String verificationComment, List<UUID> evidenceDocumentIds) {
}
