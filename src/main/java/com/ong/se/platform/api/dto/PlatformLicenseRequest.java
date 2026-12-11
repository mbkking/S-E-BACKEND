package com.ong.se.platform.api.dto;
import java.time.LocalDate;
public record PlatformLicenseRequest(String planCode, String status, LocalDate startsAt, LocalDate endsAt, Integer maxUsers, String notes) {}
