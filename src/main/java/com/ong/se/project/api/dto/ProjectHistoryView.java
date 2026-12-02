// DTO ProjectHistoryView du module M1 Projets et programmes.
package com.ong.se.project.api.dto;

import java.time.Instant;
import java.util.UUID;

public record ProjectHistoryView(UUID id, String action, String statusFrom, String statusTo, UUID actorId,
		String comment, Instant occurredAt) {}
