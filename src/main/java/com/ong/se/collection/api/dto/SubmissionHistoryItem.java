// DTO SubmissionHistoryItem du module M4.
package com.ong.se.collection.api.dto;
import java.time.Instant; import java.util.UUID;
public record SubmissionHistoryItem(String type, String action, String reason, UUID actorId, Instant at, Integer versionNumber) {}
