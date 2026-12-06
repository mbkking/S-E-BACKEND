// DTO EvidenceView du module M7.
package com.ong.se.evaluation.api.dto;

import java.util.UUID;

public record EvidenceView(
        UUID id,
        UUID findingId,
        UUID documentId,
        String reference,
        String source,
        String title,
        String note) {
}
