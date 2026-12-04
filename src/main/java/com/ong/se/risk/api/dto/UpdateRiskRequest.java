// DTO UpdateRiskRequest du module M9.
package com.ong.se.risk.api.dto;
import java.util.UUID;
public record UpdateRiskRequest(String title, String category, String description, UUID ownerId, String status, String justification, UUID activityId, UUID resultId, UUID correctiveActionId, UUID residualRiskId) {}
