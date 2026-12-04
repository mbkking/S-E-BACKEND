// DTO ProjectPartnerRequest.
package com.ong.se.project.api.dto;
import java.time.LocalDate; import java.util.UUID;
import jakarta.validation.constraints.NotNull;
public record ProjectPartnerRequest(@NotNull UUID partnerId, String role, LocalDate startDate, LocalDate endDate) {}
