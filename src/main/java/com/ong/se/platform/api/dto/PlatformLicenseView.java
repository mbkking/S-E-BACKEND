package com.ong.se.platform.api.dto;
import java.time.LocalDate; import java.util.UUID;
public record PlatformLicenseView(UUID id, UUID clientId, String planCode, String status, LocalDate startsAt, LocalDate endsAt, Integer maxUsers, String notes) {}
