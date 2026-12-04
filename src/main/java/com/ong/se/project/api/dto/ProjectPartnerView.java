// DTO ProjectPartnerView.
package com.ong.se.project.api.dto;
import java.time.LocalDate; import java.util.UUID;
public record ProjectPartnerView(UUID id, UUID projectId, UUID partnerId, String partnerName, String role, LocalDate startDate, LocalDate endDate, boolean active) {}
