// DTO PartnerRequest.
package com.ong.se.project.api.dto;
import jakarta.validation.constraints.NotBlank;
public record PartnerRequest(@NotBlank String name, String contactEmail, Boolean active) {}
