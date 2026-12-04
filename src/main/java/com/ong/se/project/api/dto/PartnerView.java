// DTO PartnerView.
package com.ong.se.project.api.dto;
import java.util.UUID;
public record PartnerView(UUID id, String name, String contactEmail, boolean active) {}
