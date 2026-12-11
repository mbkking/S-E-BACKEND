// DTO de consultation d'un connecteur de collecte (M4, B43). Le secret n'est jamais expose.
package com.ong.se.collection.api.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ConnectorView(
        UUID id,
        UUID projectId,
        UUID formId,
        String name,
        String provider,
        String serverUrl,
        String sourceRef,
        String username,
        boolean hasSecret,
        Map<String, String> fieldMapping,
        boolean active,
        boolean autoSync,
        Instant lastSyncAt,
        String lastCursor,
        String lastStatus,
        String lastMessage,
        int lastImported,
        int lastDuplicates,
        int lastErrors,
        Instant createdAt,
        Instant updatedAt,
        long version) {
}
