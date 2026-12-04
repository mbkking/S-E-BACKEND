// DTO CompleteMilestoneRequest (A2.3).
package com.ong.se.project.api.dto;
import java.util.List; import java.util.UUID;
public record CompleteMilestoneRequest(String comment, List<UUID> evidenceDocumentIds) {}
