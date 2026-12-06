// DTO RiskHistoryView du module M9.
package com.ong.se.risk.api.dto;
import java.time.Instant; import java.util.UUID;
public record RiskHistoryView(UUID id, String subjectType, UUID subjectId, String action, String details, UUID actorId, Instant occurredAt) {}
